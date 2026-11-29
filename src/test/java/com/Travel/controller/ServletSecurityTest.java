package com.Travel.controller;

import com.Travel.service.ItineraryService;
import com.Travel.service.RazorpayService;
import com.Travel.service.RazorpayService.RazorpayOrder;
import com.Travel.service.SearchService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.io.BufferedReader;
import java.io.PrintWriter;
import java.io.StringReader;
import java.io.StringWriter;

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
}
