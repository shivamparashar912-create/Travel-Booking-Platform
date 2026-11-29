package com.Travel.dao;

import com.Travel.model.Booking;

import java.util.List;

/**
 * Data Access Object interface for {@link Booking} persistence operations.
 */
public interface BookingDAO {

    /**
     * Persists a new booking record in the database.
     *
     * @param booking booking domain object to save
     * @return {@code true} if the booking was persisted; {@code false} otherwise
     */
    boolean createBooking(Booking booking);

    /**
     * Retrieves all bookings placed by the traveler with the given email address.
     *
     * @param email traveler email address
     * @return list of matching bookings ordered newest first
     */
    List<Booking> findByTravelerEmail(String email);
}
