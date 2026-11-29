package com.Travel.service;

import com.Travel.model.Flight;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Service layer encapsulating travel catalog lookup, class-based pricing,
 * and availability filtering across travel modes.
 */
public class SearchService {

    private static final String DEFAULT_ORIGIN = "New Delhi";
    private static final String DEFAULT_DESTINATION = "Goa";
    private static final String DEFAULT_TRAVEL_CLASS = "Economy";
    private static final String DEFAULT_SERVICE_TYPE = "Flight";
    private static final String DEFAULT_DURATION = "5";
    private static final double PREMIUM_MULTIPLIER = 2.5;
    private static final double STANDARD_MULTIPLIER = 1.0;

    private static final Map<String, List<FlightTemplate>> CATALOG = Map.of(
            "Flight", List.of(
                    new FlightTemplate("Vistara Airlines", "UK-988", "08:30 AM", "11:00 AM", "Non-Stop", 5400, true),
                    new FlightTemplate("Air India", "AI-214", "11:15 AM", "01:45 PM", "1-Stop", 4800, true),
                    new FlightTemplate("IndiGo", "6E-554", "04:00 PM", "06:15 PM", "Non-Stop", 3900, true)
            ),
            "Hotel", List.of(
                    new FlightTemplate("Taj Exotica Resort", "Luxury", "Check-in: 2PM", "Check-out: 11AM", "Top Rated", 15000, true),
                    new FlightTemplate("Marriott Courtyard", "Premium", "Check-in: 3PM", "Check-out: 12PM", "Poolside", 9000, true)
            ),
            "Homestay", List.of(
                    new FlightTemplate("Beachfront Villa", "Entire Home", "Check-in: 1PM", "Check-out: 11AM", "Cozy", 4000, true),
                    new FlightTemplate("Mountain Cabin", "Private Room", "Check-in: 2PM", "Check-out: 10AM", "Nature", 2500, true)
            ),
            "Train", List.of(
                    new FlightTemplate("Rajdhani Express", "AC 1st Class", "04:00 PM", "08:30 AM", "Fastest", 3000, true),
                    new FlightTemplate("Shatabdi Express", "AC Chair Car", "06:00 AM", "12:00 PM", "Morning", 1800, true)
            ),
            "Bus", List.of(
                    new FlightTemplate("Volvo Multi-Axle Sleeper", "AC", "10:00 PM", "07:00 AM", "Overnight", 1500, true),
                    new FlightTemplate("Zingbus Premium", "Semi-Sleeper", "11:30 PM", "08:30 AM", "WiFi", 1200, true)
            ),
            "Cab", List.of(
                    new FlightTemplate("Uber Intercity Sedan", "Private", "Pickup Now", "Drop-off", "AC", 3500, true),
                    new FlightTemplate("Ola Outstation SUV", "6-Seater", "Pickup Now", "Drop-off", "Spacious", 5500, true)
            )
    );

    /**
     * Searches available listings for the requested travel mode and applies class pricing.
     *
     * @param origin      origin city or station
     * @param destination destination city or property
     * @param travelClass requested travel class or tier
     * @param serviceType travel service mode ({@code Flight}, {@code Hotel}, etc.)
     * @param duration    trip duration in days
     * @return normalized search result containing available listings
     */
    public SearchResult search(String origin, String destination, String travelClass,
                               String serviceType, String duration) {
        String safeOrigin = (origin == null || origin.isBlank()) ? DEFAULT_ORIGIN : origin.trim();
        String safeDest = (destination == null || destination.isBlank()) ? DEFAULT_DESTINATION : destination.trim();
        String safeClass = (travelClass == null || travelClass.isBlank()) ? DEFAULT_TRAVEL_CLASS : travelClass.trim();
        String safeService = (serviceType == null || serviceType.isBlank()) ? DEFAULT_SERVICE_TYPE : serviceType.trim();
        String safeDuration = (duration == null || duration.isBlank()) ? DEFAULT_DURATION : duration.trim();

        double priceMult = "Premium".equals(safeClass) ? PREMIUM_MULTIPLIER : STANDARD_MULTIPLIER;
        List<FlightTemplate> templates = CATALOG.getOrDefault(safeService, List.of());

        List<Flight> listings = new ArrayList<>();
        for (FlightTemplate template : templates) {
            Flight item = template.toFlight(priceMult);
            if (isAvailable(item)) {
                listings.add(item);
            }
        }

        return new SearchResult(listings, safeOrigin, safeDest, safeService, safeClass, safeDuration);
    }

    /**
     * Checks whether a listing item is available and priced validly.
     *
     * @param listing candidate listing item
     * @return {@code true} if available for booking
     */
    public boolean isAvailable(Flight listing) {
        return listing != null && listing.isAvailable() && listing.getPrice() > 0;
    }

    private record FlightTemplate(String airline, String code, String dep, String arr,
                                  String duration, int basePrice, boolean available) {
        private Flight toFlight(double multiplier) {
            return new Flight(airline, code, dep, arr, duration, (int) (basePrice * multiplier), available);
        }
    }

    /**
     * Normalized search response returned by {@link SearchService}.
     *
     * @param listings    available travel listings
     * @param origin      normalized origin
     * @param destination normalized destination
     * @param serviceType normalized travel mode
     * @param travelClass normalized class/tier
     * @param duration    normalized duration string
     */
    public record SearchResult(List<Flight> listings, String origin, String destination,
                               String serviceType, String travelClass, String duration) {
    }
}
