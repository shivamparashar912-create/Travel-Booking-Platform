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

/**
 * Service layer for Razorpay server-side order creation, HMAC-SHA256 payment
 * signature verification, and verified transaction persistence.
 */
public class RazorpayService {

    private static final String ORDERS_ENDPOINT = "https://api.razorpay.com/v1/orders";
    private static final String HMAC_SHA256 = "HmacSHA256";
    private static final String PLACEHOLDER_KEY_ID = "your_razorpay_key_id";
    private static final String PLACEHOLDER_KEY_SECRET = "your_razorpay_key_secret";

    private final HttpClient httpClient;
    private final TransactionDAO transactionDAO;
    private final BookingDAO bookingDAO;

    /**
     * Creates a {@link RazorpayService} with default HTTP client and JDBC DAOs.
     */
    public RazorpayService() {
        this(
                HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build(),
                new TransactionDAOImpl(),
                new BookingDAOImpl()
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
        this.httpClient = httpClient;
        this.transactionDAO = transactionDAO;
        this.bookingDAO = bookingDAO;
    }

    /**
     * Creates a Razorpay order on the server using the Razorpay Orders API.
     *
     * @param amountInr total amount in INR (must be &gt; 0)
     * @param itemName  item or service being booked
     * @return created order details including server-generated {@code orderId}
     */
    public RazorpayOrder createOrder(int amountInr, String itemName) {
        if (amountInr <= 0) {
            throw new BookingException("Order amount must be greater than zero.");
        }
        String safeItem = Validator.requireNonBlank(itemName, "Item name");

        String keyId = requireConfiguredKey(AppConfig.getRazorpayKeyId(), PLACEHOLDER_KEY_ID, "RAZORPAY_KEY_ID");
        String keySecret = requireConfiguredKey(
                AppConfig.getRazorpayKeySecret(), PLACEHOLDER_KEY_SECRET, "RAZORPAY_KEY_SECRET");

        long amountPaise = (long) amountInr * 100L;
        String receipt = "rcpt_" + System.currentTimeMillis();

        Map<String, Object> bodyMap = new LinkedHashMap<>();
        bodyMap.put("amount", amountPaise);
        bodyMap.put("currency", "INR");
        bodyMap.put("receipt", receipt);

        String authToken = Base64.getEncoder()
                .encodeToString((keyId + ":" + keySecret).getBytes(StandardCharsets.UTF_8));

        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(ORDERS_ENDPOINT))
                .timeout(Duration.ofSeconds(15))
                .header("Content-Type", "application/json")
                .header("Authorization", "Basic " + authToken)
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
            return new RazorpayOrder(orderIdObj.toString(), amountPaise, "INR", keyId, safeItem);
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
     * Verifies the Razorpay signature and only then persists the booking and successful transaction.
     *
     * @param userEmail authenticated traveler email
     * @param itemName  booked item name
     * @param amountInr payment amount in INR
     * @param orderId   Razorpay order ID
     * @param paymentId Razorpay payment ID
     * @param signature Razorpay HMAC signature
     * @return persisted {@link Transaction}
     */
    public Transaction verifyAndSaveTransaction(String userEmail, String itemName, int amountInr,
                                                String orderId, String paymentId, String signature) {
        String validEmail = Validator.validateEmail(userEmail);
        String validItem = Validator.requireNonBlank(itemName, "Item name");
        if (amountInr <= 0) {
            throw new BookingException("Payment amount must be greater than zero.");
        }

        if (!verifyPaymentSignature(orderId, paymentId, signature)) {
            throw new AuthenticationException("Payment signature verification failed.");
        }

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
                paymentId.trim(),
                orderId.trim(),
                BigDecimal.valueOf(amountInr),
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
