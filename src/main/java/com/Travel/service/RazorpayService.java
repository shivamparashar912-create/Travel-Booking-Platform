package com.Travel.service;

import com.Travel.config.AppConfig;
import com.Travel.dao.BookingDAO;
import com.Travel.dao.TransactionDAO;
import com.Travel.dao.impl.BookingDAOImpl;
import com.Travel.dao.impl.TransactionDAOImpl;
import com.Travel.exception.AuthenticationException;
import com.Travel.exception.BookingException;
import com.Travel.model.Booking;
import com.Travel.model.Transaction;
import com.Travel.util.JsonUtil;
import com.Travel.util.Validator;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.io.IOException;
import java.math.BigDecimal;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.security.InvalidKeyException;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Duration;
import java.time.LocalDate;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Service layer for Razorpay server-side order creation using authoritative server pricing,
 * HMAC-SHA256 payment signature verification, payment amount validation, and transaction persistence.
 */
public class RazorpayService {

    private static final String ORDERS_ENDPOINT = "https://api.razorpay.com/v1/orders";
    private static final String PAYMENTS_ENDPOINT = "https://api.razorpay.com/v1/payments/";
    private static final String HMAC_SHA256 = "HmacSHA256";
    private static final String PLACEHOLDER_KEY_ID = "your_razorpay_key_id";
    private static final String PLACEHOLDER_KEY_SECRET = "your_razorpay_key_secret";

    private final HttpClient httpClient;
    private final TransactionDAO transactionDAO;
    private final BookingDAO bookingDAO;
    private final SearchService searchService;
    private final Map<String, PendingOrder> pendingOrders = new ConcurrentHashMap<>();

    /**
     * Creates a {@link RazorpayService} with default HTTP client, JDBC DAOs, and {@link SearchService}.
     */
    public RazorpayService() {
        this(
                HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build(),
                new TransactionDAOImpl(),
                new BookingDAOImpl(),
                new SearchService()
        );
    }

    /**
     * Creates a {@link RazorpayService} with injected dependencies (for testing).
     *
     * @param httpClient     HTTP client instance
     * @param transactionDAO transaction data access object
     * @param bookingDAO     booking data access object
     */
    public RazorpayService(HttpClient httpClient, TransactionDAO transactionDAO, BookingDAO bookingDAO) {
        this(httpClient, transactionDAO, bookingDAO, new SearchService());
    }

    /**
     * Creates a {@link RazorpayService} with injected dependencies including {@link SearchService}.
     *
     * @param httpClient     HTTP client instance
     * @param transactionDAO transaction data access object
     * @param bookingDAO     booking data access object
     * @param searchService  catalog pricing lookup service
     */
    public RazorpayService(HttpClient httpClient, TransactionDAO transactionDAO,
                           BookingDAO bookingDAO, SearchService searchService) {
        this.httpClient = httpClient;
        this.transactionDAO = transactionDAO;
        this.bookingDAO = bookingDAO;
        this.searchService = searchService;
    }

    /**
     * Looks up the authoritative server-side price for the given item and creates
     * a Razorpay order on the server using that amount.
     *
     * @param userEmail authenticated user email
     * @param itemName  item or service being booked
     * @return created order details including server-generated {@code orderId}
     */
    public RazorpayOrder createOrder(String userEmail, String itemName) {
        String validEmail = Validator.validateEmail(userEmail);
        String safeItem = Validator.requireNonBlank(itemName, "Item name");
        int serverPriceInr = resolveAvailablePriceInr(safeItem);

        String keyId = requireConfiguredKey(AppConfig.getRazorpayKeyId(), PLACEHOLDER_KEY_ID, "RAZORPAY_KEY_ID");
        String keySecret = requireConfiguredKey(
                AppConfig.getRazorpayKeySecret(), PLACEHOLDER_KEY_SECRET, "RAZORPAY_KEY_SECRET");

        long amountPaise = (long) serverPriceInr * 100L;
        String receipt = "rcpt_" + System.currentTimeMillis();

        Map<String, Object> bodyMap = new LinkedHashMap<>();
        bodyMap.put("amount", amountPaise);
        bodyMap.put("currency", "INR");
        bodyMap.put("receipt", receipt);

        String authHeader = buildBasicAuthHeader(keyId, keySecret);

        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(ORDERS_ENDPOINT))
                .timeout(Duration.ofSeconds(15))
                .header("Content-Type", "application/json")
                .header("Authorization", authHeader)
                .POST(HttpRequest.BodyPublishers.ofString(JsonUtil.toJsonObject(bodyMap), StandardCharsets.UTF_8))
                .build();

        try {
            HttpResponse<String> response =
                    httpClient.send(request, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
            if (response.statusCode() < 200 || response.statusCode() >= 300) {
                throw new BookingException("Failed to create Razorpay order (HTTP " + response.statusCode() + ").");
            }

            Map<String, Object> parsed = JsonUtil.parseObject(response.body());
            Object orderIdObj = parsed.get("id");
            if (orderIdObj == null || orderIdObj.toString().isBlank()) {
                throw new BookingException("Razorpay order response missing order ID.");
            }
            String orderId = orderIdObj.toString().trim();
            pendingOrders.put(orderId, new PendingOrder(orderId, validEmail, safeItem, amountPaise));
            return new RazorpayOrder(orderId, amountPaise, "INR", keyId, safeItem);
        } catch (IOException e) {
            throw new BookingException("Network error creating Razorpay order.");
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new BookingException("Razorpay order creation was interrupted.");
        }
    }

    /**
     * Verifies a Razorpay payment signature using HMAC-SHA256 of {@code orderId + "|" + paymentId}
     * keyed with {@code RAZORPAY_KEY_SECRET}.
     *
     * @param orderId   Razorpay order ID
     * @param paymentId Razorpay payment ID
     * @param signature Razorpay hexadecimal signature returned to Checkout
     * @return {@code true} if signature matches; {@code false} otherwise
     */
    public boolean verifyPaymentSignature(String orderId, String paymentId, String signature) {
        String validOrderId = Validator.requireNonBlank(orderId, "Razorpay order ID");
        String validPaymentId = Validator.requireNonBlank(paymentId, "Razorpay payment ID");
        String validSignature = Validator.requireNonBlank(signature, "Razorpay signature");
        String keySecret = requireConfiguredKey(
                AppConfig.getRazorpayKeySecret(), PLACEHOLDER_KEY_SECRET, "RAZORPAY_KEY_SECRET");

        String payload = validOrderId + "|" + validPaymentId;
        String expectedSignature = computeHmacSha256Hex(payload, keySecret);

        return MessageDigest.isEqual(
                expectedSignature.getBytes(StandardCharsets.UTF_8),
                validSignature.toLowerCase().getBytes(StandardCharsets.UTF_8)
        );
    }

    /**
     * Verifies the Razorpay signature, fetches the verified payment from Razorpay to ensure
     * the paid amount matches the server-side order amount, and persists the booking and transaction.
     *
     * @param userEmail authenticated traveler email
     * @param itemName  booked item name
     * @param orderId   Razorpay order ID
     * @param paymentId Razorpay payment ID
     * @param signature Razorpay HMAC signature
     * @return persisted {@link Transaction}
     */
    public Transaction verifyAndSaveTransaction(String userEmail, String itemName,
                                                String orderId, String paymentId, String signature) {
        String validEmail = Validator.validateEmail(userEmail);
        String validItem = Validator.requireNonBlank(itemName, "Item name");
        String validOrderId = Validator.requireNonBlank(orderId, "Razorpay order ID");
        String validPaymentId = Validator.requireNonBlank(paymentId, "Razorpay payment ID");

        if (!verifyPaymentSignature(validOrderId, validPaymentId, signature)) {
            throw new AuthenticationException("Payment signature verification failed.");
        }

        int serverPriceInr = resolveAvailablePriceInr(validItem);
        long expectedOrderAmountPaise = (long) serverPriceInr * 100L;

        PendingOrder pending = pendingOrders.get(validOrderId);
        if (pending != null) {
            if (!pending.userEmail().equalsIgnoreCase(validEmail)
                    || !pending.itemName().equalsIgnoreCase(validItem)
                    || pending.amountPaise() != expectedOrderAmountPaise) {
                throw new AuthenticationException("Order details do not match server order record.");
            }
        }

        long verifiedPaidAmountPaise = fetchAndValidatePaymentAmountPaise(validPaymentId, validOrderId);
        if (verifiedPaidAmountPaise != expectedOrderAmountPaise) {
            throw new AuthenticationException("Verified payment amount does not match the order amount.");
        }

        pendingOrders.remove(validOrderId);

        Booking booking = new Booking(validEmail, validItem, LocalDate.now().toString(), 1, "confirmed");
        Integer bookingId = null;
        try {
            if (bookingDAO.createBooking(booking) && booking.getId() > 0) {
                bookingId = booking.getId();
            }
        } catch (RuntimeException ignored) {
            // Keep transaction persistence resilient if no matching catalog listing row exists
        }

        Transaction tx = new Transaction(
                bookingId,
                validEmail,
                validItem,
                validPaymentId,
                validOrderId,
                BigDecimal.valueOf(serverPriceInr),
                "INR",
                "success"
        );
        return transactionDAO.save(tx);
    }

    /**
     * Retrieves verified payment transactions for the given user email.
     *
     * @param userEmail authenticated user email
     * @return list of transactions ordered newest first
     */
    public List<Transaction> getTransactionsForUser(String userEmail) {
        String validEmail = Validator.validateEmail(userEmail);
        return transactionDAO.findByUserEmail(validEmail);
    }

    private int resolveAvailablePriceInr(String itemName) {
        return searchService.findAvailablePriceInr(itemName)
                .orElseThrow(() -> new BookingException("Selected item is unavailable or not recognized."));
    }

    private long fetchAndValidatePaymentAmountPaise(String paymentId, String expectedOrderId) {
        String keyId = requireConfiguredKey(AppConfig.getRazorpayKeyId(), PLACEHOLDER_KEY_ID, "RAZORPAY_KEY_ID");
        String keySecret = requireConfiguredKey(
                AppConfig.getRazorpayKeySecret(), PLACEHOLDER_KEY_SECRET, "RAZORPAY_KEY_SECRET");

        String encodedPaymentId = URLEncoder.encode(paymentId, StandardCharsets.UTF_8);
        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(PAYMENTS_ENDPOINT + encodedPaymentId))
                .timeout(Duration.ofSeconds(15))
                .header("Authorization", buildBasicAuthHeader(keyId, keySecret))
                .GET()
                .build();

        try {
            HttpResponse<String> response =
                    httpClient.send(request, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
            if (response.statusCode() < 200 || response.statusCode() >= 300) {
                throw new AuthenticationException("Unable to verify payment details with Razorpay.");
            }

            Map<String, Object> parsed = JsonUtil.parseObject(response.body());
            Object orderIdObj = parsed.get("order_id");
            if (orderIdObj == null || !expectedOrderId.equals(orderIdObj.toString().trim())) {
                throw new AuthenticationException("Verified payment order ID does not match.");
            }

            Object statusObj = parsed.get("status");
            String status = statusObj != null ? statusObj.toString().trim() : "";
            if (!"captured".equalsIgnoreCase(status) && !"authorized".equalsIgnoreCase(status)) {
                throw new BookingException("Payment was not authorized or captured.");
            }

            Object amountObj = parsed.get("amount");
            if (!(amountObj instanceof Number num)) {
                throw new AuthenticationException("Verified payment is missing amount.");
            }
            return num.longValue();
        } catch (IOException e) {
            throw new BookingException("Network error verifying Razorpay payment amount.");
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new BookingException("Razorpay payment verification was interrupted.");
        }
    }

    private String buildBasicAuthHeader(String keyId, String keySecret) {
        String authToken = Base64.getEncoder()
                .encodeToString((keyId + ":" + keySecret).getBytes(StandardCharsets.UTF_8));
        return "Basic " + authToken;
    }

    private String requireConfiguredKey(String value, String placeholder, String keyName) {
        if (value == null || value.isBlank() || placeholder.equals(value)) {
            throw new BookingException("Payment gateway is not configured (" + keyName + " missing).");
        }
        return value;
    }

    private String computeHmacSha256Hex(String data, String secret) {
        try {
            Mac mac = Mac.getInstance(HMAC_SHA256);
            mac.init(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), HMAC_SHA256));
            byte[] rawHmac = mac.doFinal(data.getBytes(StandardCharsets.UTF_8));
            StringBuilder hex = new StringBuilder(rawHmac.length * 2);
            for (byte b : rawHmac) {
                hex.append(String.format("%02x", b));
            }
            return hex.toString();
        } catch (NoSuchAlgorithmException | InvalidKeyException e) {
            throw new BookingException("Unable to compute payment signature.");
        }
    }

    private record PendingOrder(String orderId, String userEmail, String itemName, long amountPaise) {
    }

    /**
     * Server-created Razorpay order details returned to the checkout client.
     *
     * @param orderId     Razorpay order identifier
     * @param amountPaise amount in paise
     * @param currency    currency code
     * @param keyId       public Razorpay Key ID
     * @param itemName    booked item description
     */
    public record RazorpayOrder(String orderId, long amountPaise, String currency, String keyId, String itemName) {
    }
}
