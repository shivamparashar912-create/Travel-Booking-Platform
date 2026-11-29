package com.Travel.service;

import com.Travel.config.AppConfig;
import com.Travel.util.JsonUtil;

import java.io.IOException;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Map;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Service responsible for generating travel itineraries and answering travel assistant queries
 * using the Google Gemini API on the server side, with deterministic offline fallback support.
 */
public class ItineraryService {

    private static final Logger LOGGER = Logger.getLogger(ItineraryService.class.getName());
    private static final String GEMINI_BASE_URL = "https://generativelanguage.googleapis.com/v1beta/models/";
    private static final String PLACEHOLDER_KEY = "your_gemini_api_key";

    private final HttpClient httpClient;

    /**
     * Creates an {@link ItineraryService} with a default {@link HttpClient}.
     */
    public ItineraryService() {
        this(HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(10))
                .build());
    }

    /**
     * Creates an {@link ItineraryService} with a supplied {@link HttpClient} (for testing).
     *
     * @param httpClient HTTP client instance
     */
    public ItineraryService(HttpClient httpClient) {
        this.httpClient = httpClient;
    }

    /**
     * Generates a multi-day itinerary for the specified destination and arrival mode.
     * Falls back to an offline itinerary if the API key is missing or the Gemini request fails.
     *
     * @param destination target destination name
     * @param serviceType arrival travel mode (e.g., Flight, Hotel, Train)
     * @param days        requested trip duration in days
     * @return itinerary result containing content and fallback status
     */
    public ItineraryResult generateItinerary(String destination, String serviceType, int days) {
        String safeDest = (destination == null || destination.isBlank()) ? "Goa" : destination.trim();
        String safeService = (serviceType == null || serviceType.isBlank()) ? "Flight" : serviceType.trim();
        int safeDays = Math.max(1, Math.min(days, 30));

        String placesCount = resolvePlacesCount(safeDays);
        String prompt = "Act as an expert travel guide. Create a " + safeDays
                + "-day travel itinerary and route map for " + safeDest + ".\n"
                + "Requirements:\n"
                + "1. You MUST include " + placesCount + " famous places in " + safeDest + ".\n"
                + "2. Outline the best logical travel route between these places.\n"
                + "3. The user is arriving via " + safeService + ".\n"
                + "Keep it highly structured, brief, and use plain text with **bold** headings and bullet points.";

        String model = AppConfig.getGeminiModel();
        String aiText = callGemini(prompt, model);
        if (aiText != null) {
            return new ItineraryResult(aiText, false, model, "");
        }

        String fallbackText = buildOfflineItinerary(safeDest, safeService, safeDays);
        return new ItineraryResult(
                fallbackText,
                true,
                model,
                "High Demand: Instantly switched to Offline Guide"
        );
    }

    /**
     * Answers a free-form travel assistant question from the dashboard chatbot.
     * Falls back to a concise offline response if Gemini is unavailable.
     *
     * @param message user message
     * @return chat result containing assistant reply and fallback status
     */
    public ItineraryResult chat(String message) {
        String safeMsg = message == null ? "" : message.trim();
        String model = AppConfig.getGeminiModel();
        String prompt = "You are a travel agent. Be concise. " + safeMsg;

        String aiText = callGemini(prompt, model);
        if (aiText != null) {
            return new ItineraryResult(aiText, false, model, "");
        }

        String offlineReply = buildOfflineChatReply(safeMsg);
        return new ItineraryResult(
                offlineReply,
                true,
                model,
                "Offline Travel Assistant active"
        );
    }

    private String callGemini(String prompt, String model) {
        String apiKey = AppConfig.getGeminiApiKey();
        if (apiKey == null || apiKey.isBlank() || PLACEHOLDER_KEY.equals(apiKey)) {
            LOGGER.info("GEMINI_API_KEY is not configured; using offline fallback.");
            return null;
        }

        String encodedModel = URLEncoder.encode(model, StandardCharsets.UTF_8);
        String endpoint = GEMINI_BASE_URL + encodedModel + ":generateContent";
        String requestBody = JsonUtil.buildGeminiRequestBody(prompt);

        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(endpoint))
                .timeout(Duration.ofSeconds(15))
                .header("Content-Type", "application/json")
                .header("x-goog-api-key", apiKey)
                .POST(HttpRequest.BodyPublishers.ofString(requestBody, StandardCharsets.UTF_8))
                .build();

        try {
            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
            if (response.statusCode() < 200 || response.statusCode() >= 300) {
                LOGGER.log(Level.WARNING, "Gemini API returned status {0}", response.statusCode());
                return null;
            }
            String text = JsonUtil.extractGeminiText(response.body());
            if (text == null || text.isBlank()) {
                LOGGER.warning("Gemini API response did not contain generated text.");
                return null;
            }
            return text;
        } catch (IOException e) {
            LOGGER.log(Level.WARNING, "Network error calling Gemini API", e);
            return null;
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            LOGGER.log(Level.WARNING, "Gemini API request interrupted", e);
            return null;
        }
    }

    private String resolvePlacesCount(int days) {
        if (days <= 2) {
            return "2 to 3";
        }
        if (days == 5) {
            return "5 to 6";
        }
        if (days >= 10) {
            return "exactly 10";
        }
        return "3 to 4";
    }

    private String buildOfflineItinerary(String destination, String serviceType, int days) {
        Map<String, String> offlineGuides = Map.of(
                "goa", "**Day 1:** Arrive via " + serviceType + ", relax at Baga Beach & enjoy local seafood.\n"
                        + "**Day 2:** Rent a scooter, visit Fort Aguada and Chapora Fort.\n"
                        + "**Day 3:** Trek to Dudhsagar Waterfalls and explore spice plantations.\n"
                        + "**Day 4:** Visit the Basilica of Bom Jesus in Old Goa.\n"
                        + "**Day 5:** Morning shopping at Anjuna Flea Market, departure.",
                "maldives", "**Day 1:** Arrive via " + serviceType + " & speedboat transfer to your overwater villa.\n"
                        + "**Day 2:** Morning snorkeling at Banana Reef.\n"
                        + "**Day 3:** Relaxing spa day and sunset dolphin cruise.\n"
                        + "**Day 4:** Submarine tour and beachside BBQ dinner.\n"
                        + "**Day 5:** Morning leisure and departure to Male.",
                "dubai", "**Day 1:** Arrive via " + serviceType + ", explore Dubai Mall & watch the Burj Khalifa fountains.\n"
                        + "**Day 2:** Afternoon Desert Safari with dune bashing and BBQ.\n"
                        + "**Day 3:** Visit the Palm Jumeirah and Atlantis waterpark.\n"
                        + "**Day 4:** Old Dubai tour (Gold Souk and Abra ride on Dubai Creek).\n"
                        + "**Day 5:** Shopping and departure.",
                "bali", "**Day 1:** Arrive via " + serviceType + ", check into Ubud, visit the Monkey Forest.\n"
                        + "**Day 2:** Early morning Mount Batur sunrise trek.\n"
                        + "**Day 3:** Explore the Tegallalang Rice Terraces.\n"
                        + "**Day 4:** Move to Seminyak, watch the sunset at Uluwatu Temple.\n"
                        + "**Day 5:** Beach day and departure.",
                "paris", "**Day 1:** Arrive via " + serviceType + " and evening Seine River Cruise.\n"
                        + "**Day 2:** Visit the Eiffel Tower and Arc de Triomphe.\n"
                        + "**Day 3:** Full day at the Louvre Museum and Notre-Dame.\n"
                        + "**Day 4:** Day trip to the Palace of Versailles.\n"
                        + "**Day 5:** Montmartre walk, Sacre-Coeur, and departure.",
                "tokyo", "**Day 1:** Arrive via " + serviceType + ", explore Shinjuku neon lights.\n"
                        + "**Day 2:** Shibuya Crossing and Meiji Shrine.\n"
                        + "**Day 3:** Morning at Tsukiji Outer Market, afternoon in Akihabara.\n"
                        + "**Day 4:** Visit Senso-ji Temple in Asakusa.\n"
                        + "**Day 5:** Tokyo Skytree and departure.",
                "swiss alps", "**Day 1:** Arrive via " + serviceType + " in Interlaken, walk by Lake Thun.\n"
                        + "**Day 2:** Train ride to Jungfraujoch (Top of Europe).\n"
                        + "**Day 3:** Cable car to Grindelwald First, cliff walk.\n"
                        + "**Day 4:** Explore Lauterbrunnen waterfalls.\n"
                        + "**Day 5:** Transfer to Zurich/Geneva for departure.",
                "kerala", "**Day 1:** Arrive via " + serviceType + " in Kochi, see the Chinese Fishing Nets.\n"
                        + "**Day 2:** Drive to Munnar, explore the tea gardens.\n"
                        + "**Day 3:** Jeep safari in Thekkady Wildlife Sanctuary.\n"
                        + "**Day 4:** Overnight stay on an Alleppey Houseboat.\n"
                        + "**Day 5:** Morning canoe ride, departure.",
                "singapore", "**Day 1:** Arrive via " + serviceType + ", visit Marina Bay Sands and Merlion Park.\n"
                        + "**Day 2:** Full day at Gardens by the Bay & Cloud Forest.\n"
                        + "**Day 3:** Sentosa Island & Universal Studios.\n"
                        + "**Day 4:** Night Safari at Singapore Zoo.\n"
                        + "**Day 5:** Shopping at Orchard Road, departure.",
                "london", "**Day 1:** Arrive via " + serviceType + ", ride the London Eye.\n"
                        + "**Day 2:** Buckingham Palace Guard Change, Westminster Abbey, Big Ben.\n"
                        + "**Day 3:** Explore the British Museum and Oxford Street.\n"
                        + "**Day 4:** Visit the Tower of London and Tower Bridge.\n"
                        + "**Day 5:** Hyde Park stroll, departure."
        );

        String matched = offlineGuides.get(destination.toLowerCase());
        if (matched != null) {
            return matched;
        }
        return "**Day 1:** Arrive in " + destination + " via " + serviceType + " and explore local landmarks.\n"
                + "**Day 2:** Full-day sightseeing tour of major attractions.\n"
                + "**Day " + Math.max(3, days) + ":** Local cuisine, shopping, and departure.";
    }

    private String buildOfflineChatReply(String message) {
        String lower = message.toLowerCase();
        for (String dest : new String[]{"Goa", "Maldives", "Dubai", "Bali", "Paris", "Tokyo", "Swiss Alps", "Kerala", "Singapore", "London"}) {
            if (lower.contains(dest.toLowerCase())) {
                return "**Offline Guide for " + dest + ":**\n" + buildOfflineItinerary(dest, "Flight", 5);
            }
        }
        return "I am currently in offline mode, so I cannot reach Gemini live right now. "
                + "Try searching for destinations like **Goa, Maldives, Dubai, Bali, Paris, Tokyo, Swiss Alps, Kerala, Singapore, or London** "
                + "to view instant offline itineraries!";
    }

    /**
     * Immutable result returned by {@link ItineraryService}.
     *
     * @param content  generated or fallback itinerary/chat text
     * @param fallback {@code true} when offline fallback was used
     * @param model    Gemini model name configured for the request
     * @param notice   optional user-facing status notice
     */
    public record ItineraryResult(String content, boolean fallback, String model, String notice) {
    }
}
