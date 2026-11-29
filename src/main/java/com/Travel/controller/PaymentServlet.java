package com.Travel.controller;

import com.Travel.exception.AuthenticationException;
import com.Travel.exception.BookingException;
import com.Travel.exception.DataAccessException;
import com.Travel.exception.ValidationException;
import com.Travel.model.Transaction;
import com.Travel.service.RazorpayService;
import com.Travel.service.RazorpayService.RazorpayOrder;
import com.Travel.util.JsonUtil;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import java.io.BufferedReader;
import java.io.IOException;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Controller servlet handling Razorpay order creation and server-side payment
 * signature verification for authenticated users.
 */
@WebServlet("/PaymentServlet")
public class PaymentServlet extends HttpServlet {

    private static final Logger LOGGER = Logger.getLogger(PaymentServlet.class.getName());

    private final RazorpayService razorpayService;

    /**
     * Default constructor used by the servlet container.
     */
    public PaymentServlet() {
        this(new RazorpayService());
    }

    /**
     * Constructor allowing service injection for unit testing.
     *
     * @param razorpayService Razorpay payment service
     */
    public PaymentServlet(RazorpayService razorpayService) {
        this.razorpayService = razorpayService;
    }

    /**
     * Processes {@code createOrder} and {@code verify} payment requests as JSON.
     *
     * @param request  the HTTP servlet request
     * @param response the HTTP servlet response
     * @throws ServletException if servlet processing fails
     * @throws IOException      if an I/O error occurs
     */
    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response) throws ServletException, IOException {
        response.setContentType("application/json");
        response.setCharacterEncoding("UTF-8");

        HttpSession session = request.getSession(false);
        if (session == null || session.getAttribute("loggedUser") == null) {
            writeError(response, HttpServletResponse.SC_UNAUTHORIZED, "Authentication required.");
            return;
        }

        String loggedUser = (String) session.getAttribute("loggedUser");
        Map<String, Object> jsonInput = readJsonBodyIfPresent(request);
        String action = getParam(request, jsonInput, "action");

        try {
            if ("createOrder".equalsIgnoreCase(action)) {
                String itemName = getParam(request, jsonInput, "itemName");
                int amount = parsePositiveInt(getParam(request, jsonInput, "amount"));
                RazorpayOrder order = razorpayService.createOrder(amount, itemName);

                Map<String, Object> result = new LinkedHashMap<>();
                result.put("success", true);
                result.put("orderId", order.orderId());
                result.put("amount", order.amountPaise());
                result.put("currency", order.currency());
                result.put("keyId", order.keyId());
                result.put("userEmail", loggedUser);
                response.setStatus(HttpServletResponse.SC_OK);
                response.getWriter().write(JsonUtil.toJsonObject(result));
            } else if ("verify".equalsIgnoreCase(action)) {
                String itemName = getParam(request, jsonInput, "itemName");
                int amount = parsePositiveInt(getParam(request, jsonInput, "amount"));
                String orderId = getParam(request, jsonInput, "razorpay_order_id");
                String paymentId = getParam(request, jsonInput, "razorpay_payment_id");
                String signature = getParam(request, jsonInput, "razorpay_signature");

                Transaction tx = razorpayService.verifyAndSaveTransaction(
                        loggedUser, itemName, amount, orderId, paymentId, signature);

                Map<String, Object> result = new LinkedHashMap<>();
                result.put("success", true);
                result.put("transactionId", tx.getId());
                result.put("paymentId", tx.getPaymentId());
                result.put("orderId", tx.getOrderId());
                result.put("status", tx.getStatus());
                response.setStatus(HttpServletResponse.SC_OK);
                response.getWriter().write(JsonUtil.toJsonObject(result));
            } else {
                writeError(response, HttpServletResponse.SC_BAD_REQUEST, "Unsupported payment action.");
            }
        } catch (ValidationException | BookingException e) {
            writeError(response, HttpServletResponse.SC_BAD_REQUEST, e.getMessage());
        } catch (AuthenticationException e) {
            writeError(response, HttpServletResponse.SC_FORBIDDEN, e.getMessage());
        } catch (DataAccessException e) {
            LOGGER.log(Level.SEVERE, "Database error processing payment", e);
            writeError(response, HttpServletResponse.SC_INTERNAL_SERVER_ERROR, "Unable to record transaction.");
        }
    }

    private Map<String, Object> readJsonBodyIfPresent(HttpServletRequest request) throws IOException {
        String contentType = request.getContentType();
        if (contentType == null || !contentType.toLowerCase().contains("application/json")) {
            return null;
        }
        StringBuilder sb = new StringBuilder();
        try (BufferedReader reader = request.getReader()) {
            String line;
            while ((line = reader.readLine()) != null) {
                sb.append(line);
            }
        }
        if (sb.isEmpty()) {
            return null;
        }
        try {
            return JsonUtil.parseObject(sb.toString());
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    private String getParam(HttpServletRequest request, Map<String, Object> jsonInput, String name) {
        if (jsonInput != null && jsonInput.get(name) != null) {
            return jsonInput.get(name).toString().trim();
        }
        String val = request.getParameter(name);
        return val != null ? val.trim() : "";
    }

    private int parsePositiveInt(String raw) {
        try {
            return Integer.parseInt(raw);
        } catch (NumberFormatException e) {
            throw new ValidationException("Amount must be a valid integer.");
        }
    }

    private void writeError(HttpServletResponse response, int status, String message) throws IOException {
        Map<String, Object> error = new LinkedHashMap<>();
        error.put("success", false);
        error.put("error", message);
        response.setStatus(status);
        response.getWriter().write(JsonUtil.toJsonObject(error));
    }
}
