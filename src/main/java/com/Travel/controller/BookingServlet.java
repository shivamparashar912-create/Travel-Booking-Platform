package com.Travel.controller;

import com.Travel.exception.BookingException;
import com.Travel.exception.DataAccessException;
import com.Travel.exception.ValidationException;
import com.Travel.model.Booking;
import com.Travel.service.BookingService;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import java.io.IOException;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Controller servlet handling travel booking requests, delegating validation,
 * availability checks, and persistence to {@link BookingService}.
 */
@WebServlet("/BookingServlet")
public class BookingServlet extends HttpServlet {

    private static final Logger LOGGER = Logger.getLogger(BookingServlet.class.getName());

    private final BookingService bookingService;

    /**
     * Default constructor used by the servlet container.
     */
    public BookingServlet() {
        this(new BookingService());
    }

    /**
     * Constructor allowing service injection for unit testing.
     *
     * @param bookingService booking service instance
     */
    public BookingServlet(BookingService bookingService) {
        this.bookingService = bookingService;
    }

    /**
     * Processes booking submission requests for authenticated users.
     *
     * @param request  the HTTP servlet request
     * @param response the HTTP servlet response
     * @throws ServletException if forwarding fails
     * @throws IOException      if an I/O error occurs during redirect or forward
     */
    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        HttpSession session = request.getSession(false);
        if (session == null || session.getAttribute("loggedUser") == null) {
            response.sendRedirect("login.jsp");
            return;
        }

        String email = (String) session.getAttribute("loggedUser");
        String destination = request.getParameter("destination");
        String travelDate = request.getParameter("travelDate");
        String travellers = request.getParameter("travellers");

        try {
            Booking booking = bookingService.createBooking(email, destination, travelDate, travellers);
            request.setAttribute("bookingSuccess",
                    "Success! Your trip to " + booking.getDestination() + " has been booked.");
        } catch (ValidationException | BookingException e) {
            request.setAttribute("bookingError", e.getMessage());
        } catch (DataAccessException e) {
            LOGGER.log(Level.SEVERE, "Database error while creating booking", e);
            request.setAttribute("bookingError", "Failed to book your trip. Please try again.");
        }

        request.getRequestDispatcher("dashboard.jsp").forward(request, response);
    }
}
