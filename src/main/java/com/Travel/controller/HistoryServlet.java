package com.Travel.controller;

import com.Travel.exception.DataAccessException;
import com.Travel.exception.ValidationException;
import com.Travel.model.Booking;
import com.Travel.model.Transaction;
import com.Travel.service.BookingService;
import com.Travel.service.RazorpayService;
import com.Travel.util.JsonUtil;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import java.io.IOException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Controller servlet returning booking and payment transaction history
 * for the currently authenticated user.
 */
@WebServlet("/HistoryServlet")
public class HistoryServlet extends HttpServlet {

    private static final Logger LOGGER = Logger.getLogger(HistoryServlet.class.getName());

    private final RazorpayService razorpayService;
    private final BookingService bookingService;

    /**
     * Default constructor used by the servlet container.
     */
    public HistoryServlet() {
        this(new RazorpayService(), new BookingService());
    }

    /**
     * Constructor allowing service injection for unit testing.
     *
     * @param razorpayService payment service for transaction history
     * @param bookingService  booking service for booking history
     */
    public HistoryServlet(RazorpayService razorpayService, BookingService bookingService) {
        this.razorpayService = razorpayService;
        this.bookingService = bookingService;
    }

    /**
     * Returns JSON trip and transaction history for an authenticated session,
     * or HTTP 401 when no user is logged in.
     *
     * @param request  the HTTP servlet request
     * @param response the HTTP servlet response
     * @throws ServletException if servlet processing fails
     * @throws IOException      if an I/O error occurs
     */
    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response) throws ServletException, IOException {
        response.setContentType("application/json");
        response.setCharacterEncoding("UTF-8");

        HttpSession session = request.getSession(false);
        if (session == null || session.getAttribute("loggedUser") == null) {
            Map<String, Object> error = new LinkedHashMap<>();
            error.put("success", false);
            error.put("error", "Authentication required.");
            response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
            response.getWriter().write(JsonUtil.toJsonObject(error));
            return;
        }

        String loggedUser = (String) session.getAttribute("loggedUser");

        try {
            List<Transaction> transactions = razorpayService.getTransactionsForUser(loggedUser);
            List<Booking> bookings = bookingService.getBookingsForUser(loggedUser);

            List<Map<String, Object>> txList = new ArrayList<>();
            for (Transaction tx : transactions) {
                Map<String, Object> item = new LinkedHashMap<>();
                item.put("id", tx.getId());
                item.put("itemName", tx.getItemName());
                item.put("paymentId", tx.getPaymentId());
                item.put("orderId", tx.getOrderId());
                item.put("amount", tx.getAmount() != null ? tx.getAmount().toPlainString() : "0");
                item.put("currency", tx.getCurrency());
                item.put("status", tx.getStatus());
                item.put("createdAt", tx.getCreatedAt() != null ? tx.getCreatedAt().toString() : "");
                txList.add(item);
            }

            List<Map<String, Object>> bookingList = new ArrayList<>();
            for (Booking booking : bookings) {
                Map<String, Object> item = new LinkedHashMap<>();
                item.put("id", booking.getId());
                item.put("destination", booking.getDestination());
                item.put("status", booking.getStatus());
                item.put("bookingDate", booking.getBookingDate() != null ? booking.getBookingDate().toString() : "");
                bookingList.add(item);
            }

            Map<String, Object> payload = new LinkedHashMap<>();
            payload.put("success", true);
            payload.put("transactions", txList);
            payload.put("bookings", bookingList);
            response.setStatus(HttpServletResponse.SC_OK);
            response.getWriter().write(JsonUtil.toJsonObject(payload));
        } catch (ValidationException e) {
            Map<String, Object> error = new LinkedHashMap<>();
            error.put("success", false);
            error.put("error", e.getMessage());
            response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            response.getWriter().write(JsonUtil.toJsonObject(error));
        } catch (DataAccessException e) {
            LOGGER.log(Level.SEVERE, "Database error loading history", e);
            Map<String, Object> error = new LinkedHashMap<>();
            error.put("success", false);
            error.put("error", "Unable to load history.");
            response.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
            response.getWriter().write(JsonUtil.toJsonObject(error));
        }
    }
}
