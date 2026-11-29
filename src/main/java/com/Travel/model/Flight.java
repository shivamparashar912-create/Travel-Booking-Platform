package com.Travel.model;

/**
 * Represents a travel listing item (flight, hotel, homestay, train, bus, or cab)
 * returned by search results.
 */
public class Flight {

    private final String airline;
    private final String flightCode;
    private final String departureTime;
    private final String arrivalTime;
    private final String duration;
    private final int price;
    private final boolean available;

    /**
     * Creates an available travel listing item.
     *
     * @param airline       provider or property name
     * @param flightCode    service code or tier label
     * @param departureTime departure or check-in time
     * @param arrivalTime   arrival or check-out time
     * @param duration      route type or highlight
     * @param price         price in INR
     */
    public Flight(String airline, String flightCode, String departureTime, String arrivalTime, String duration, int price) {
        this(airline, flightCode, departureTime, arrivalTime, duration, price, true);
    }

    /**
     * Creates a travel listing item with explicit availability status.
     *
     * @param airline       provider or property name
     * @param flightCode    service code or tier label
     * @param departureTime departure or check-in time
     * @param arrivalTime   arrival or check-out time
     * @param duration      route type or highlight
     * @param price         price in INR
     * @param available     whether seats or rooms are currently available
     */
    public Flight(String airline, String flightCode, String departureTime, String arrivalTime,
                  String duration, int price, boolean available) {
        this.airline = airline;
        this.flightCode = flightCode;
        this.departureTime = departureTime;
        this.arrivalTime = arrivalTime;
        this.duration = duration;
        this.price = price;
        this.available = available;
    }

    /**
     * Returns the provider or property name.
     *
     * @return provider name
     */
    public String getAirline() {
        return airline;
    }

    /**
     * Returns the service code or category label.
     *
     * @return service code
     */
    public String getFlightCode() {
        return flightCode;
    }

    /**
     * Returns the departure or check-in time.
     *
     * @return departure time
     */
    public String getDepartureTime() {
        return departureTime;
    }

    /**
     * Returns the arrival or check-out time.
     *
     * @return arrival time
     */
    public String getArrivalTime() {
        return arrivalTime;
    }

    /**
     * Returns the route descriptor or highlight tag.
     *
     * @return duration or tag
     */
    public String getDuration() {
        return duration;
    }

    /**
     * Returns the listing price in INR.
     *
     * @return price in INR
     */
    public int getPrice() {
        return price;
    }

    /**
     * Indicates whether this listing is currently available for booking.
     *
     * @return {@code true} if available; {@code false} if sold out
     */
    public boolean isAvailable() {
        return available;
    }
}
