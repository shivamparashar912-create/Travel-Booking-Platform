package com.Travel.controller;

import com.Travel.exception.DataAccessException;
import com.Travel.exception.ValidationException;
import com.Travel.model.Booking;
import com.Travel.model.Transaction;
import com.Travel.service.BookingService;
import com.Travel.service.RazorpayService;
import com.Travel.util.CsvUtil;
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
 * (as JSON or downloadable CSV) for the currently authenticated user only.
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
     * Returns trip and transaction history as JSON, or as a CSV attachment when
     * {@code export=csv} is requested, enforcing an authenticated session (HTTP 401 otherwise).
     *
     * @param request  the HTTP servlet request
     * @param response the HTTP servlet response
     * @throws ServletException if servlet processing fails
     * @throws IOException      if an I/O error occurs
     */
    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response) throws ServletException, IOException {
        HttpSession session = request.getSession(false);
        if (session == null || session.getAttribute("loggedUser") == null) {
            response.setContentType("application/json");
            response.setCharacterEncoding("UTF-8");
            Map<String, Object> error = new LinkedHashMap<>();
            error.put("success", false);
            error.put("error", "Authentication required.");
            response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
            response.getWriter().write(JsonUtil.toJsonObject(error));
            return;
        }

        String loggedUser = (String) session.getAttribute("loggedUser");
        String exportFormat = request.getParameter("export");

        try {
            List<Transaction> transactions = razorpayService.getTransactionsForUser(loggedUser);
            List<Booking> bookings = bookingService.getBookingsForUser(loggedUser);

            if ("csv".equalsIgnoreCase(exportFormat)) {
                response.setContentType("text/csv");
                response.setCharacterEncoding("UTF-8");
                response.setHeader("Content-Disposition", "attachment; filename=\"travel-history.csv\"");
                response.setHeader("X-Content-Type-Options", "nosniff");
                response.setStatus(HttpServletResponse.SC_OK);
                response.getWriter().write(buildHistoryCsv(transactions, bookings));
                return;
            }

            response.setContentType("application/json");
            response.setCharacterEncoding("UTF-8");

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
            response.setContentType("application/json");
            response.setCharacterEncoding("UTF-8");
            Map<String, Object> error = new LinkedHashMap<>();
            error.put("success", false);
            error.put("error", e.getMessage());
            response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            response.getWriter().write(JsonUtil.toJsonObject(error));
        } catch (DataAccessException e) {
            LOGGER.log(Level.SEVERE, "Database error loading history", e);
            response.setContentType("application/json");
            response.setCharacterEncoding("UTF-8");
            Map<String, Object> error = new LinkedHashMap<>();
            error.put("success", false);
            error.put("error", "Unable to load history.");
            response.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
            response.getWriter().write(JsonUtil.toJsonObject(error));
        }
    }

    /**
     * Formats user transactions and bookings into an RFC 4180 CSV string.
     *
     * @param transactions user transactions
     * @param bookings     user bookings
     * @return CSV content with header row
     */
    public String buildHistoryCsv(List<Transaction> transactions, List<Booking> bookings) {
        StringBuilder csv = new StringBuilder("RecordType,ID,ItemOrDestination,PaymentID,OrderID,Amount,Currency,Status,Date\n");
        if (transactions != null) {
            for (Transaction tx : transactions) {
                csv.append("Transaction").append(',')
                        .append(tx.getId()).append(',')
                        .append(CsvUtil.escapeCell(tx.getItemName())).append(',')
                        .append(CsvUtil.escapeCell(tx.getPaymentId())).append(',')
                        .append(CsvUtil.escapeCell(tx.getOrderId())).append(',')
                        .append(CsvUtil.escapeCell(tx.getAmount() != null ? tx.getAmount().toPlainString() : "0")).append(',')
                        .append(CsvUtil.escapeCell(tx.getCurrency() != null ? tx.getCurrency() : "INR")).append(',')
                        .append(CsvUtil.escapeCell(tx.getStatus())).append(',')
                        .append(CsvUtil.escapeCell(tx.getCreatedAt() != null ? tx.getCreatedAt().toString() : ""))
                        .append('\n');
            }
        }
        if (bookings != null) {
            for (Booking booking : bookings) {
                csv.append("Booking").append(',')
                        .append(booking.getId()).append(',')
                        .append(CsvUtil.escapeCell(booking.getDestination())).append(',')
                        .append(',')
                        .append(',')
                        .append(',')
                        .append(',')
                        .append(CsvUtil.escapeCell(booking.getStatus())).append(',')
                        .append(CsvUtil.escapeCell(booking.getBookingDate() != null ? booking.getBookingDate().toString() : ""))
                        .append('\n');
            }
        }
        return csv.toString();
    }
}
