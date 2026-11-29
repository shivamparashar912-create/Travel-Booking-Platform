package com.Travel.service;

import com.Travel.config.AppConfig;
import com.Travel.service.ItineraryService.ItineraryResult;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Unit tests for Gemini API offline fallback behavior in {@link ItineraryService}.
 */
@ExtendWith(MockitoExtension.class)
class ItineraryServiceTest {

    @Mock
    private HttpClient httpClient;

    @Mock
    private HttpResponse<String> httpResponse;

    @BeforeEach
    void setUpConfig() throws IOException {
        String config = "GEMINI_API_KEY=unit_test_api_key\nGEMINI_MODEL=gemini-2.5-flash-test\n";
        AppConfig.loadFromStream(new ByteArrayInputStream(config.getBytes(StandardCharsets.UTF_8)));
    }

    @AfterEach
    void resetConfig() {
        AppConfig.reload();
    }

    /**
     * Verifies that when the mocked Gemini HTTP call fails (HTTP 503 or IOException),
     * {@link ItineraryService} falls back to the offline itinerary using the configured model name.
     */
    @Test
    @SuppressWarnings("unchecked")
    void shouldFallBackToOfflineItineraryWhenGeminiHttpCallFails() throws Exception {
        ItineraryService service = new ItineraryService(httpClient);

        when(httpResponse.statusCode()).thenReturn(503);
        when(httpClient.send(any(HttpRequest.class), any(HttpResponse.BodyHandler.class)))
                .thenReturn(httpResponse)
                .thenThrow(new IOException("Simulated network outage"));

        ItineraryResult httpErrorResult = service.generateItinerary("Goa", "Flight", 5);
        assertTrue(httpErrorResult.fallback());
        assertEquals("gemini-2.5-flash-test", httpErrorResult.model());
        assertTrue(httpErrorResult.content().contains("Baga Beach"));

        ItineraryResult networkErrorResult = service.generateItinerary("Tokyo", "Flight", 5);
        assertTrue(networkErrorResult.fallback());
        assertEquals("gemini-2.5-flash-test", networkErrorResult.model());
        assertTrue(networkErrorResult.content().contains("Shinjuku"));

        verify(httpClient, times(2)).send(any(HttpRequest.class), any(HttpResponse.BodyHandler.class));
    }
}
