package com.Travel.controller;

import com.Travel.dao.BookingDAO;
import com.Travel.dao.TransactionDAO;
import com.Travel.model.Booking;
import com.Travel.model.Transaction;
import com.Travel.service.BookingService;
import com.Travel.service.RazorpayService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.io.PrintWriter;
import java.io.StringWriter;
import java.math.BigDecimal;
import java.net.http.HttpClient;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/**
 * Unit tests for user-scoped transaction history retrieval in {@link HistoryServlet} and {@link RazorpayService}.
 */
@ExtendWith(MockitoExtension.class)
class TransactionHistoryTest {

    @Mock
    private HttpClient httpClient;

    @Mock
    private TransactionDAO transactionDAO;

    @Mock
    private BookingDAO bookingDAO;

    @Mock
    private HttpServletRequest request;

    @Mock
    private HttpServletResponse response;

    @Mock
    private HttpSession session;

    /**
     * Verifies that history requires authentication and queries only the logged-in user's transactions.
     */
    @Test
    void shouldFilterTransactionHistoryByAuthenticatedUser() throws Exception {
        RazorpayService razorpayService = new RazorpayService(httpClient, transactionDAO, bookingDAO);
        BookingService bookingService = new BookingService(bookingDAO);
        HistoryServlet servlet = new HistoryServlet(razorpayService, bookingService);

        // Unauthenticated request returns 401 and does not query DAOs
        StringWriter unauthWriter = new StringWriter();
        when(request.getSession(false)).thenReturn(null);
        when(response.getWriter()).thenReturn(new PrintWriter(unauthWriter));

        servlet.doGet(request, response);
        verify(response).setStatus(HttpServletResponse.SC_UNAUTHORIZED);
        verifyNoInteractions(transactionDAO, bookingDAO);

        // Authenticated request returns only that user's records
        Transaction aliceTx = new Transaction(
                1, "alice@example.com", "Taj Exotica", "pay_alice_1", "order_1",
                BigDecimal.valueOf(15400), "INR", "success");
        Booking aliceBooking = new Booking("alice@example.com", "Taj Exotica", "2026-12-10", 2, "confirmed");

        when(transactionDAO.findByUserEmail("alice@example.com")).thenReturn(List.of(aliceTx));
        when(bookingDAO.findByTravelerEmail("alice@example.com")).thenReturn(List.of(aliceBooking));
        when(request.getSession(false)).thenReturn(session);
        when(session.getAttribute("loggedUser")).thenReturn("alice@example.com");

        StringWriter authWriter = new StringWriter();
        when(response.getWriter()).thenReturn(new PrintWriter(authWriter));

        servlet.doGet(request, response);

        verify(transactionDAO).findByUserEmail("alice@example.com");
        verify(bookingDAO).findByTravelerEmail("alice@example.com");
        List<Transaction> serviceResult = razorpayService.getTransactionsForUser("alice@example.com");
        assertEquals(1, serviceResult.size());
        assertEquals("pay_alice_1", serviceResult.get(0).getPaymentId());

        String json = authWriter.toString();
        assertTrue(json.contains("pay_alice_1"));
        assertFalse(json.contains("bob@example.com"));
    }

    /**
     * Verifies that {@code HistoryServlet?export=csv} enforces authentication and exports
     * only the logged-in user's records with CSV header and formula-injection escaping.
     */
    @Test
    void shouldExportCsvOnlyForLoggedInUser() throws Exception {
        RazorpayService razorpayService = new RazorpayService(httpClient, transactionDAO, bookingDAO);
        BookingService bookingService = new BookingService(bookingDAO);
        HistoryServlet servlet = new HistoryServlet(razorpayService, bookingService);

        when(request.getSession(false)).thenReturn(null);
        StringWriter unauthOut = new StringWriter();
        when(response.getWriter()).thenReturn(new PrintWriter(unauthOut));
        servlet.doGet(request, response);
        verify(response).setStatus(HttpServletResponse.SC_UNAUTHORIZED);
        verifyNoInteractions(transactionDAO, bookingDAO);

        Transaction tx = new Transaction(
                5, "alice@example.com", "=Taj, Exotica", "pay_csv_1", "order_csv_1",
                BigDecimal.valueOf(15400), "INR", "success");
        Booking booking = new Booking("alice@example.com", "Goa", "2026-12-15", 2, "confirmed");
        booking.setId(7);

        when(request.getSession(false)).thenReturn(session);
        when(session.getAttribute("loggedUser")).thenReturn("alice@example.com");
        when(request.getParameter("export")).thenReturn("csv");
        when(transactionDAO.findByUserEmail("alice@example.com")).thenReturn(List.of(tx));
        when(bookingDAO.findByTravelerEmail("alice@example.com")).thenReturn(List.of(booking));

        StringWriter csvOut = new StringWriter();
        when(response.getWriter()).thenReturn(new PrintWriter(csvOut));

        servlet.doGet(request, response);

        verify(response).setContentType("text/csv");
        verify(response).setHeader("Content-Disposition", "attachment; filename=\"travel-history.csv\"");
        verify(transactionDAO).findByUserEmail("alice@example.com");
        verify(bookingDAO).findByTravelerEmail("alice@example.com");

        String csv = csvOut.toString();
        assertTrue(csv.startsWith("RecordType,ID,ItemOrDestination,PaymentID,OrderID,Amount,Currency,Status,Date\n"));
        assertTrue(csv.contains("\"'=Taj, Exotica\""));
        assertTrue(csv.contains("pay_csv_1"));
        assertTrue(csv.contains("Booking,7,Goa"));
    }
}
