package com.Travel.service;

import com.Travel.model.Flight;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.OptionalInt;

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

    private static final Map<String, PriceEntry> ITEM_PRICES = Map.ofEntries(
            // Flights
            Map.entry("vistara airlines", new PriceEntry(5400, true)),
            Map.entry("air india", new PriceEntry(4800, true)),
            Map.entry("indigo", new PriceEntry(3900, true)),
            Map.entry("spicejet", new PriceEntry(3200, false)),
            Map.entry("akasa air", new PriceEntry(4100, true)),
            Map.entry("vistara premium", new PriceEntry(8500, true)),
            Map.entry("air india express", new PriceEntry(3600, true)),
            Map.entry("indigo red-eye", new PriceEntry(2900, true)),
            Map.entry("spicejet max", new PriceEntry(4700, false)),
            Map.entry("airasia india", new PriceEntry(3800, true)),
            // Hotels
            Map.entry("taj exotica", new PriceEntry(15400, true)),
            Map.entry("taj exotica resort", new PriceEntry(15000, true)),
            Map.entry("marriott suites", new PriceEntry(12000, true)),
            Map.entry("marriott courtyard", new PriceEntry(9000, true)),
            Map.entry("radisson blu", new PriceEntry(8500, false)),
            Map.entry("holiday inn", new PriceEntry(5500, true)),
            Map.entry("novotel", new PriceEntry(7200, true)),
            Map.entry("hyatt regency", new PriceEntry(18000, true)),
            Map.entry("lemon tree", new PriceEntry(4000, true)),
            Map.entry("itc grand", new PriceEntry(14500, false)),
            Map.entry("ibis styles", new PriceEntry(3500, true)),
            Map.entry("the leela", new PriceEntry(22000, true)),
            // Homestays
            Map.entry("cozy hill cabin", new PriceEntry(4500, true)),
            Map.entry("seaside retreat", new PriceEntry(8500, true)),
            Map.entry("heritage haveli", new PriceEntry(6000, false)),
            Map.entry("urban loft", new PriceEntry(3500, true)),
            Map.entry("farmhouse stay", new PriceEntry(5000, true)),
            Map.entry("mountain chalet", new PriceEntry(9200, true)),
            Map.entry("riverside cottage", new PriceEntry(4800, true)),
            Map.entry("bamboo treehouse", new PriceEntry(7500, false)),
            Map.entry("desert camp", new PriceEntry(5500, true)),
            Map.entry("backwater houseboat", new PriceEntry(12000, true)),
            Map.entry("beachfront villa", new PriceEntry(4000, true)),
            Map.entry("mountain cabin", new PriceEntry(2500, true)),
            // Trains
            Map.entry("rajdhani express", new PriceEntry(2800, true)),
            Map.entry("shatabdi express", new PriceEntry(1500, true)),
            Map.entry("vande bharat", new PriceEntry(1800, false)),
            Map.entry("duronto express", new PriceEntry(2400, true)),
            Map.entry("garib rath", new PriceEntry(900, true)),
            Map.entry("sampark kranti", new PriceEntry(1200, true)),
            Map.entry("mail/express", new PriceEntry(450, true)),
            Map.entry("tejas express", new PriceEntry(2100, false)),
            Map.entry("jan shatabdi", new PriceEntry(600, true)),
            Map.entry("humsafar express", new PriceEntry(1600, true)),
            // Buses
            Map.entry("volvo multi-axle ac", new PriceEntry(1800, true)),
            Map.entry("volvo multi-axle sleeper", new PriceEntry(1500, true)),
            Map.entry("zingbus premium", new PriceEntry(1200, true)),
            Map.entry("scania semi-sleeper", new PriceEntry(1200, true)),
            Map.entry("state roadways", new PriceEntry(450, true)),
            Map.entry("srs travels", new PriceEntry(2100, false)),
            Map.entry("redbus smartbus", new PriceEntry(1900, true)),
            Map.entry("vrl logistics", new PriceEntry(1100, true)),
            Map.entry("orange tours", new PriceEntry(2000, true)),
            Map.entry("kallada travels", new PriceEntry(1700, false)),
            Map.entry("chartered bus", new PriceEntry(950, true)),
            Map.entry("neeta travels", new PriceEntry(1850, true)),
            // Cabs
            Map.entry("uber premier", new PriceEntry(1200, true)),
            Map.entry("uber premium", new PriceEntry(1200, true)),
            Map.entry("uber intercity sedan", new PriceEntry(3500, true)),
            Map.entry("ola outstation suv", new PriceEntry(5500, true)),
            Map.entry("ola mini", new PriceEntry(800, true)),
            Map.entry("makemytrip outstation", new PriceEntry(3500, true)),
            Map.entry("savaari cabs", new PriceEntry(2800, false)),
            Map.entry("local shared taxi", new PriceEntry(400, true)),
            Map.entry("uber xl", new PriceEntry(1800, true)),
            Map.entry("ola prime sedan", new PriceEntry(1000, true)),
            Map.entry("meru cabs", new PriceEntry(1500, false)),
            Map.entry("zoomcar", new PriceEntry(4500, true)),
            Map.entry("blusmart ev", new PriceEntry(900, true))
    );

    /**
     * Looks up the authoritative server-side price in INR for an available listing item.
     *
     * @param itemName listing name
     * @return price in INR if the item exists and is available; empty otherwise
     */
    public OptionalInt findAvailablePriceInr(String itemName) {
        if (itemName == null || itemName.isBlank()) {
            return OptionalInt.empty();
        }
        PriceEntry entry = ITEM_PRICES.get(itemName.trim().toLowerCase());
        if (entry == null || !entry.available()) {
            return OptionalInt.empty();
        }
        return OptionalInt.of(entry.priceInr());
    }

    /**
     * Filters and sorts travel listings by keyword text, price range, availability, and sort order.
     *
     * @param listings      source list of listings
     * @param query         optional text query matched against airline/provider and description
     * @param minPrice      optional inclusive minimum price in INR (nullable)
     * @param maxPrice      optional inclusive maximum price in INR (nullable)
     * @param availableOnly when {@code true}, excludes sold-out listings
     * @param priceSort     sort mode ({@code "low"}, {@code "high"}, or {@code "none"})
     * @return filtered and sorted list of listings
     */
    public List<Flight> filterListings(List<Flight> listings, String query, Integer minPrice,
                                       Integer maxPrice, boolean availableOnly, String priceSort) {
        if (listings == null || listings.isEmpty()) {
            return List.of();
        }
        String normalizedQuery = (query == null) ? "" : query.trim().toLowerCase();
        List<Flight> filtered = new ArrayList<>();
        for (Flight item : listings) {
            if (item == null) {
                continue;
            }
            if (availableOnly && !item.isAvailable()) {
                continue;
            }
            if (minPrice != null && item.getPrice() < minPrice) {
                continue;
            }
            if (maxPrice != null && item.getPrice() > maxPrice) {
                continue;
            }
            if (!normalizedQuery.isEmpty()) {
                String haystack = (safeLower(item.getAirline()) + " "
                        + safeLower(item.getFlightCode()) + " "
                        + safeLower(item.getDuration())).trim();
                if (!haystack.contains(normalizedQuery)) {
                    continue;
                }
            }
            filtered.add(item);
        }

        if ("low".equalsIgnoreCase(priceSort)) {
            filtered.sort(Comparator.comparingInt(Flight::getPrice));
        } else if ("high".equalsIgnoreCase(priceSort)) {
            filtered.sort(Comparator.comparingInt(Flight::getPrice).reversed());
        }
        return filtered;
    }

    private String safeLower(String val) {
        return val == null ? "" : val.toLowerCase();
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

    private record PriceEntry(int priceInr, boolean available) {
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
