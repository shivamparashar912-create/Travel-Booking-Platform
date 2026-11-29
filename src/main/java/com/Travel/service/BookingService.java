package com.Travel.service;

import com.Travel.dao.BookingDAO;
import com.Travel.dao.impl.BookingDAOImpl;
import com.Travel.exception.BookingException;
import com.Travel.model.Booking;
import com.Travel.model.Flight;
import com.Travel.util.Validator;

import java.util.List;

/**
 * Service layer for validating booking requests, checking availability constraints,
 * and persisting travel bookings.
 */
public class BookingService {

    private static final int MIN_TRAVELLERS = 1;
    private static final int MAX_TRAVELLERS_PER_BOOKING = 20;

    private final BookingDAO bookingDAO;

    /**
     * Creates a {@link BookingService} using the default JDBC {@link BookingDAOImpl}.
     */
    public BookingService() {
        this(new BookingDAOImpl());
    }

    /**
     * Creates a {@link BookingService} with an injected {@link BookingDAO}.
     *
     * @param bookingDAO booking data access object
     */
    public BookingService(BookingDAO bookingDAO) {
        this.bookingDAO = bookingDAO;
    }

    /**
     * Validates trip details, verifies booking availability rules, and creates a booking.
     *
     * @param email         traveler email address
     * @param destination   destination name
     * @param travelDate    requested travel date
     * @param travellersRaw number of travellers as string
     * @return persisted {@link Booking}
     */
    public Booking createBooking(String email, String destination, String travelDate, String travellersRaw) {
        String validEmail = Validator.validateEmail(email);
        String validDestination = Validator.requireNonBlank(destination, "Destination");
        String validTravelDate = Validator.requireNonBlank(travelDate, "Travel Date");
        int travellers = Validator.validateIntRange(
                travellersRaw, "Travellers", MIN_TRAVELLERS, MAX_TRAVELLERS_PER_BOOKING);

        if (!isSeatCapacityAvailable(travellers)) {
            throw new BookingException("Requested traveller count exceeds available capacity.");
        }

        Booking booking = new Booking(validEmail, validDestination, validTravelDate, travellers, "confirmed");
        boolean created = bookingDAO.createBooking(booking);
        if (!created) {
            throw new BookingException("Failed to book your trip. Please try again.");
        }
        return booking;
    }

    /**
     * Validates listing availability and creates a booking for a specific {@link Flight} listing.
     *
     * @param email         traveler email address
     * @param listing       selected flight or travel listing
     * @param travelDate    requested travel date
     * @param travellersRaw number of travellers as string
     * @return persisted {@link Booking}
     * @throws BookingException if the listing is null or sold out
     */
    public Booking createBooking(String email, Flight listing, String travelDate, String travellersRaw) {
        if (listing == null || !listing.isAvailable()) {
            throw new BookingException("Selected listing is sold out and cannot be booked.");
        }
        return createBooking(email, listing.getAirline(), travelDate, travellersRaw);
    }

    /**
     * Retrieves all bookings for the given traveler email address.
     *
     * @param email traveler email address
     * @return list of bookings ordered newest first
     */
    public List<Booking> getBookingsForUser(String email) {
        String validEmail = Validator.validateEmail(email);
        return bookingDAO.findByTravelerEmail(validEmail);
    }

    /**
     * Checks whether the requested number of travellers fits within single-booking capacity.
     *
     * @param travellers number of travellers
     * @return {@code true} if available; {@code false} otherwise
     */
    public boolean isSeatCapacityAvailable(int travellers) {
        return travellers >= MIN_TRAVELLERS && travellers <= MAX_TRAVELLERS_PER_BOOKING;
    }
}
