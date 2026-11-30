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
import java.util.ArrayList;
import java.util.List;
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
    private static final Duration CONNECT_TIMEOUT = Duration.ofSeconds(5);
    private static final Duration REQUEST_TIMEOUT = Duration.ofSeconds(7);

    private final HttpClient httpClient;

    /**
     * Creates an {@link ItineraryService} with a default {@link HttpClient}.
     */
    public ItineraryService() {
        this(HttpClient.newBuilder()
                .connectTimeout(CONNECT_TIMEOUT)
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
                .timeout(REQUEST_TIMEOUT)
                .header("Content-Type", "application/json")
                .header("x-goog-api-key", apiKey)
                .POST(HttpRequest.BodyPublishers.ofString(requestBody, StandardCharsets.UTF_8))
                .build();

        try {
            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
            if (response == null || response.statusCode() < 200 || response.statusCode() >= 300) {
                LOGGER.log(Level.WARNING, "Gemini API returned status {0}",
                        response != null ? response.statusCode() : -1);
                return null;
            }
            String text = JsonUtil.extractGeminiText(response.body());
            if (text == null || text.isBlank()) {
                LOGGER.warning("Gemini API response did not contain generated text.");
                return null;
            }
            return text;
        } catch (IOException e) {
            LOGGER.log(Level.WARNING, "Network/timeout error calling Gemini API", e);
            return null;
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            LOGGER.log(Level.WARNING, "Gemini API request interrupted", e);
            return null;
        } catch (RuntimeException e) {
            LOGGER.log(Level.WARNING, "Unexpected error calling Gemini API", e);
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
        Map<String, List<String>> offlineGuides = Map.of(
                "goa", List.of(
                        "Arrive via " + serviceType + ", relax at Baga Beach & enjoy local seafood.",
                        "Rent a scooter, visit Fort Aguada and Chapora Fort.",
                        "Trek to Dudhsagar Waterfalls and explore spice plantations.",
                        "Visit the Basilica of Bom Jesus in Old Goa.",
                        "Morning shopping at Anjuna Flea Market, departure."
                ),
                "maldives", List.of(
                        "Arrive via " + serviceType + " & speedboat transfer to your overwater villa.",
                        "Morning snorkeling at Banana Reef.",
                        "Relaxing spa day and sunset dolphin cruise.",
                        "Submarine tour and beachside BBQ dinner.",
                        "Morning leisure and departure to Male."
                ),
                "dubai", List.of(
                        "Arrive via " + serviceType + ", explore Dubai Mall & watch the Burj Khalifa fountains.",
                        "Afternoon Desert Safari with dune bashing and BBQ.",
                        "Visit the Palm Jumeirah and Atlantis waterpark.",
                        "Old Dubai tour (Gold Souk and Abra ride on Dubai Creek).",
                        "Shopping and departure."
                ),
                "bali", List.of(
                        "Arrive via " + serviceType + ", check into Ubud, visit the Monkey Forest.",
                        "Early morning Mount Batur sunrise trek.",
                        "Explore the Tegallalang Rice Terraces.",
                        "Move to Seminyak, watch the sunset at Uluwatu Temple.",
                        "Beach day and departure."
                ),
                "paris", List.of(
                        "Arrive via " + serviceType + " and evening Seine River Cruise.",
                        "Visit the Eiffel Tower and Arc de Triomphe.",
                        "Full day at the Louvre Museum and Notre-Dame.",
                        "Day trip to the Palace of Versailles.",
                        "Montmartre walk, Sacre-Coeur, and departure."
                ),
                "tokyo", List.of(
                        "Arrive via " + serviceType + ", explore Shinjuku neon lights.",
                        "Shibuya Crossing and Meiji Shrine.",
                        "Morning at Tsukiji Outer Market, afternoon in Akihabara.",
                        "Visit Senso-ji Temple in Asakusa.",
                        "Tokyo Skytree and departure."
                ),
                "swiss alps", List.of(
                        "Arrive via " + serviceType + " in Interlaken, walk by Lake Thun.",
                        "Train ride to Jungfraujoch (Top of Europe).",
                        "Cable car to Grindelwald First, cliff walk.",
                        "Explore Lauterbrunnen waterfalls.",
                        "Transfer to Zurich/Geneva for departure."
                ),
                "kerala", List.of(
                        "Arrive via " + serviceType + " in Kochi, see the Chinese Fishing Nets.",
                        "Drive to Munnar, explore the tea gardens.",
                        "Jeep safari in Thekkady Wildlife Sanctuary.",
                        "Overnight stay on an Alleppey Houseboat.",
                        "Morning canoe ride, departure."
                ),
                "singapore", List.of(
                        "Arrive via " + serviceType + ", visit Marina Bay Sands and Merlion Park.",
                        "Full day at Gardens by the Bay & Cloud Forest.",
                        "Sentosa Island & Universal Studios.",
                        "Night Safari at Singapore Zoo.",
                        "Shopping at Orchard Road, departure."
                ),
                "london", List.of(
                        "Arrive via " + serviceType + ", ride the London Eye.",
                        "Buckingham Palace Guard Change, Westminster Abbey, Big Ben.",
                        "Explore the British Museum and Oxford Street.",
                        "Visit the Tower of London and Tower Bridge.",
                        "Hyde Park stroll, departure."
                )
        );

        List<String> template = offlineGuides.get(destination.toLowerCase());
        List<String> selectedDays = new ArrayList<>(days);
        if (template != null) {
            if (days == 1) {
                selectedDays.add(template.get(0));
            } else if (days <= template.size()) {
                for (int i = 0; i < days - 1; i++) {
                    selectedDays.add(template.get(i));
                }
                selectedDays.add(template.get(template.size() - 1));
            } else {
                for (int i = 0; i < template.size() - 1; i++) {
                    selectedDays.add(template.get(i));
                }
                for (int d = template.size(); d < days; d++) {
                    selectedDays.add("Explore local neighborhoods, hidden gems, and cuisine in " + destination + ".");
                }
                selectedDays.add(template.get(template.size() - 1));
            }
        } else {
            selectedDays.add("Arrive in " + destination + " via " + serviceType + " and explore local landmarks.");
            for (int d = 2; d < days; d++) {
                selectedDays.add("Full-day sightseeing tour of major attractions in " + destination + ".");
            }
            if (days >= 2) {
                selectedDays.add("Local cuisine, shopping, and departure.");
            }
        }

        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < selectedDays.size(); i++) {
            if (i > 0) {
                sb.append('\n');
            }
            sb.append("**Day ").append(i + 1).append(":** ").append(selectedDays.get(i));
        }
        return sb.toString();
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
