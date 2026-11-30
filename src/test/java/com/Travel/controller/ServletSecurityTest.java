package com.Travel.controller;

import com.Travel.config.AppConfig;
import com.Travel.exception.ValidationException;
import com.Travel.service.ItineraryService;
import com.Travel.service.RazorpayService;
import com.Travel.service.RazorpayService.RazorpayOrder;
import com.Travel.service.SearchService;
import com.Travel.service.UserService;
import jakarta.servlet.RequestDispatcher;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.io.BufferedReader;
import java.io.ByteArrayInputStream;
import java.io.PrintWriter;
import java.io.StringReader;
import java.io.StringWriter;
import java.net.http.HttpClient;
import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/**
 * Unit tests verifying session checks on {@link ItineraryServlet} and {@link SearchServlet},
 * and server-side price enforcement in {@link PaymentServlet}.
 */
@ExtendWith(MockitoExtension.class)
class ServletSecurityTest {

    @Mock
    private ItineraryService itineraryService;

    @Mock
    private SearchService searchService;

    @Mock
    private RazorpayService razorpayService;

    @Mock
    private HttpServletRequest request;

    @Mock
    private HttpServletResponse response;

    @Mock
    private HttpSession session;

    /**
     * Verifies that unauthenticated requests to {@link ItineraryServlet} and {@link SearchServlet}
     * return HTTP 401 JSON without invoking services.
     */
    @Test
    void shouldReturn401JsonWhenUnauthenticatedOnItineraryAndSearchServlets() throws Exception {
        when(request.getSession(false)).thenReturn(null);

        StringWriter itineraryOut = new StringWriter();
        when(response.getWriter()).thenReturn(new PrintWriter(itineraryOut));
        new ItineraryServlet(itineraryService).doPost(request, response);
        verify(response).setStatus(HttpServletResponse.SC_UNAUTHORIZED);
        assertTrue(itineraryOut.toString().contains("\"success\":false"));
        verifyNoInteractions(itineraryService);

        StringWriter searchOut = new StringWriter();
        when(response.getWriter()).thenReturn(new PrintWriter(searchOut));
        new SearchServlet(searchService).doGet(request, response);
        verify(response, org.mockito.Mockito.times(2)).setStatus(HttpServletResponse.SC_UNAUTHORIZED);
        assertTrue(searchOut.toString().contains("Authentication required"));
        verifyNoInteractions(searchService);
    }

    /**
     * Verifies that {@link PaymentServlet} ignores client-supplied amount and creates the order
     * from the server-side item lookup.
     */
    @Test
    void shouldIgnoreClientAmountAndUseServerPriceInPaymentServlet() throws Exception {
        when(request.getSession(false)).thenReturn(session);
        when(session.getAttribute("loggedUser")).thenReturn("alice@example.com");
        when(request.getContentType()).thenReturn("application/json");
        when(request.getReader()).thenReturn(new BufferedReader(new StringReader(
                "{\"action\":\"createOrder\",\"itemName\":\"Vistara Airlines\",\"amount\":1}")));

        when(razorpayService.createOrder("alice@example.com", "Vistara Airlines"))
                .thenReturn(new RazorpayOrder("order_srv_1", 540000L, "INR", "rzp_test_k", "Vistara Airlines"));

        StringWriter out = new StringWriter();
        when(response.getWriter()).thenReturn(new PrintWriter(out));

        new PaymentServlet(razorpayService).doPost(request, response);

        verify(razorpayService).createOrder("alice@example.com", "Vistara Airlines");
        verify(response).setStatus(HttpServletResponse.SC_OK);
        assertTrue(out.toString().contains("540000"));
    }

    /**
     * Verifies that an authenticated request to {@link ItineraryServlet} returns HTTP 200 JSON
     * with the preplanned offline itinerary when no Gemini API key is configured.
     */
    @Test
    void shouldReturnHttp200OfflineItineraryJsonWhenAuthenticatedWithNoGeminiKey() throws Exception {
        AppConfig.loadFromStream(new ByteArrayInputStream("GEMINI_MODEL=gemini-2.5-flash\n".getBytes(StandardCharsets.UTF_8)));
        try {
            when(request.getSession(false)).thenReturn(session);
            when(session.getAttribute("loggedUser")).thenReturn("alice@example.com");
            when(request.getContentType()).thenReturn("application/json");
            when(request.getReader()).thenReturn(new BufferedReader(new StringReader(
                    "{\"mode\":\"itinerary\",\"destination\":\"Goa\",\"serviceType\":\"Flight\",\"duration\":5}")));

            StringWriter out = new StringWriter();
            when(response.getWriter()).thenReturn(new PrintWriter(out));

            ItineraryService offlineService = new ItineraryService(org.mockito.Mockito.mock(HttpClient.class));
            new ItineraryServlet(offlineService).doPost(request, response);

            verify(response).setStatus(HttpServletResponse.SC_OK);
            String json = out.toString();
            assertTrue(json.contains("\"success\":true"));
            assertTrue(json.contains("\"fallback\":true"));
            assertTrue(json.contains("Baga Beach"));
        } finally {
            AppConfig.reload();
        }
    }

    /**
     * Verifies that {@link LoginServlet} surfaces server validation messages and preserves
     * the {@code signup} tab when registration input fails validation.
     */
    @Test
    void shouldForwardValidationMessageAndActiveSignupTabOnInvalidSignup() throws Exception {
        UserService userService = org.mockito.Mockito.mock(UserService.class);
        RequestDispatcher dispatcher = org.mockito.Mockito.mock(RequestDispatcher.class);

        when(request.getParameter("action")).thenReturn("SIGNUP");
        when(request.getParameter("name")).thenReturn(null);
        when(request.getParameter("email")).thenReturn("alice@example.com");
        when(request.getParameter("password")).thenReturn("weak");
        when(request.getParameter("idToken")).thenReturn(null);
        when(userService.register(null, "alice@example.com", "weak"))
                .thenThrow(new ValidationException("Password must be at least 8 characters and include uppercase, lowercase, and a digit."));
        when(request.getRequestDispatcher("login.jsp")).thenReturn(dispatcher);

        new LoginServlet(userService).doPost(request, response);

        verify(request).setAttribute("errorMessage",
                "Password must be at least 8 characters and include uppercase, lowercase, and a digit.");
        verify(request).setAttribute("activeTab", "signup");
        verify(request).setAttribute("submittedEmail", "alice@example.com");
        verify(dispatcher).forward(request, response);
    }
}
