package com.Travel.service;

import com.Travel.dao.BookingDAO;
import com.Travel.exception.BookingException;
import com.Travel.exception.ValidationException;
import com.Travel.model.Booking;
import com.Travel.model.Flight;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Unit tests for booking availability rules in {@link BookingService} and {@link SearchService}.
 */
@ExtendWith(MockitoExtension.class)
class BookingAvailabilityTest {

    @Mock
    private BookingDAO bookingDAO;

    /**
     * Verifies that a sold-out flight cannot be booked while an available flight succeeds.
     */
    @Test
    void shouldRejectSoldOutFlightAndBookAvailableFlight() {
        BookingService bookingService = new BookingService(bookingDAO);
        Flight soldOutFlight = new Flight("SpiceJet", "SG-101", "06:20 AM", "08:40 AM", "Non-Stop", 3200, false);

        assertThrows(BookingException.class, () ->
                bookingService.createBooking("user@example.com", soldOutFlight, "2026-12-20", "2"));
        verify(bookingDAO, never()).createBooking(any(Booking.class));

        Flight availableFlight = new Flight("Vistara", "UK-988", "08:30 AM", "11:00 AM", "Non-Stop", 5400, true);
        when(bookingDAO.createBooking(any(Booking.class))).thenReturn(true);

        Booking booking = bookingService.createBooking("user@example.com", availableFlight, "2026-12-20", "2");
        assertEquals("confirmed", booking.getStatus());
        assertEquals("Vistara", booking.getDestination());
        verify(bookingDAO).createBooking(any(Booking.class));
    }

    /**
     * Verifies that invalid traveller counts fail validation and unavailable listings are filtered.
     */
    @Test
    void shouldRejectInvalidTravellerCapacityAndFilterUnavailableSearchResults() {
        BookingService bookingService = new BookingService(bookingDAO);
        assertFalse(bookingService.isSeatCapacityAvailable(0));
        assertFalse(bookingService.isSeatCapacityAvailable(25));
        assertTrue(bookingService.isSeatCapacityAvailable(4));

        assertThrows(ValidationException.class, () ->
                bookingService.createBooking("user@example.com", "Goa", "2026-12-20", "25"));

        SearchService searchService = new SearchService();
        assertFalse(searchService.isAvailable(
                new Flight("TestAir", "TA-1", "10:00", "12:00", "2h", 4000, false)));
        assertTrue(searchService.isAvailable(
                new Flight("TestAir", "TA-1", "10:00", "12:00", "2h", 4000, true)));
    }
}
