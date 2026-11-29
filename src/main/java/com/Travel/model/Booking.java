package com.Travel.model;

import java.time.LocalDateTime;

/**
 * Represents a travel booking placed by a traveler for a listing or trip destination.
 */
public class Booking {

    private int id;
    private int travelerId;
    private int listingId;
    private String userEmail;
    private String destination;
    private String travelDate;
    private int travellers;
    private LocalDateTime bookingDate;
    private String status;

    /**
     * Creates an empty {@link Booking} instance.
     */
    public Booking() {
    }

    /**
     * Creates a {@link Booking} from trip request details.
     *
     * @param userEmail   traveler's email address
     * @param destination destination or listing title
     * @param travelDate  scheduled travel date
     * @param travellers  number of travellers
     * @param status      booking status ({@code confirmed} or {@code cancelled})
     */
    public Booking(String userEmail, String destination, String travelDate, int travellers, String status) {
        this.userEmail = userEmail;
        this.destination = destination;
        this.travelDate = travelDate;
        this.travellers = travellers;
        this.status = status;
    }

    /**
     * Returns the booking's database ID.
     *
     * @return booking ID
     */
    public int getId() {
        return id;
    }

    /**
     * Sets the booking's database ID.
     *
     * @param id booking ID
     */
    public void setId(int id) {
        this.id = id;
    }

    /**
     * Returns the traveler's user ID.
     *
     * @return traveler user ID
     */
    public int getTravelerId() {
        return travelerId;
    }

    /**
     * Sets the traveler's user ID.
     *
     * @param travelerId traveler user ID
     */
    public void setTravelerId(int travelerId) {
        this.travelerId = travelerId;
    }

    /**
     * Returns the booked listing ID.
     *
     * @return listing ID
     */
    public int getListingId() {
        return listingId;
    }

    /**
     * Sets the booked listing ID.
     *
     * @param listingId listing ID
     */
    public void setListingId(int listingId) {
        this.listingId = listingId;
    }

    /**
     * Returns the traveler's email address.
     *
     * @return traveler email
     */
    public String getUserEmail() {
        return userEmail;
    }

    /**
     * Sets the traveler's email address.
     *
     * @param userEmail traveler email
     */
    public void setUserEmail(String userEmail) {
        this.userEmail = userEmail;
    }

    /**
     * Returns the booked destination or listing title.
     *
     * @return destination name
     */
    public String getDestination() {
        return destination;
    }

    /**
     * Sets the booked destination or listing title.
     *
     * @param destination destination name
     */
    public void setDestination(String destination) {
        this.destination = destination;
    }

    /**
     * Returns the requested travel date string.
     *
     * @return travel date
     */
    public String getTravelDate() {
        return travelDate;
    }

    /**
     * Sets the requested travel date string.
     *
     * @param travelDate travel date
     */
    public void setTravelDate(String travelDate) {
        this.travelDate = travelDate;
    }

    /**
     * Returns the number of travellers.
     *
     * @return traveller count
     */
    public int getTravellers() {
        return travellers;
    }

    /**
     * Sets the number of travellers.
     *
     * @param travellers traveller count
     */
    public void setTravellers(int travellers) {
        this.travellers = travellers;
    }

    /**
     * Returns the timestamp when the booking was recorded.
     *
     * @return booking timestamp
     */
    public LocalDateTime getBookingDate() {
        return bookingDate;
    }

    /**
     * Sets the timestamp when the booking was recorded.
     *
     * @param bookingDate booking timestamp
     */
    public void setBookingDate(LocalDateTime bookingDate) {
        this.bookingDate = bookingDate;
    }

    /**
     * Returns the booking status.
     *
     * @return booking status
     */
    public String getStatus() {
        return status;
    }

    /**
     * Sets the booking status.
     *
     * @param status booking status
     */
    public void setStatus(String status) {
        this.status = status;
    }
}
