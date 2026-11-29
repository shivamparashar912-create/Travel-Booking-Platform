package com.Travel.controller;

import com.Travel.service.ItineraryService;
import com.Travel.service.ItineraryService.ItineraryResult;
import com.Travel.util.JsonUtil;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import java.io.BufferedReader;
import java.io.IOException;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Controller servlet exposing server-side Gemini AI itinerary generation and travel chat
 * over JSON, delegating business logic and offline fallback handling to {@link ItineraryService}.
 */
@WebServlet("/ItineraryServlet")
public class ItineraryServlet extends HttpServlet {

    private final ItineraryService itineraryService;

    /**
     * Default constructor used by the servlet container.
     */
    public ItineraryServlet() {
        this(new ItineraryService());
    }

    /**
     * Constructor allowing service injection for unit testing.
     *
     * @param itineraryService service instance
     */
    public ItineraryServlet(ItineraryService itineraryService) {
        this.itineraryService = itineraryService;
    }

    /**
     * Handles GET requests by delegating to {@link #doPost(HttpServletRequest, HttpServletResponse)}.
     *
     * @param request  the HTTP servlet request
     * @param response the HTTP servlet response
     * @throws ServletException if servlet processing fails
     * @throws IOException      if an I/O error occurs
     */
    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response) throws ServletException, IOException {
        doPost(request, response);
    }

    /**
     * Processes itinerary or chat requests and returns a JSON payload.
     *
     * @param request  the HTTP servlet request
     * @param response the HTTP servlet response
     * @throws ServletException if servlet processing fails
     * @throws IOException      if an I/O error occurs
     */
    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response) throws ServletException, IOException {
        response.setContentType("application/json");
        response.setCharacterEncoding("UTF-8");

        HttpSession session = request.getSession(false);
        if (session == null || session.getAttribute("loggedUser") == null) {
            writeJsonError(response, HttpServletResponse.SC_UNAUTHORIZED, "Authentication required.");
            return;
        }

        Map<String, Object> jsonInput = readJsonBodyIfPresent(request);
        String mode = getParam(request, jsonInput, "mode", "itinerary");

        ItineraryResult result;
        if ("chat".equalsIgnoreCase(mode)) {
            String message = getParam(request, jsonInput, "message", "");
            if (message.isBlank()) {
                writeJsonError(response, HttpServletResponse.SC_BAD_REQUEST, "Message cannot be empty.");
                return;
            }
            result = itineraryService.chat(message);
        } else {
            String destination = getParam(request, jsonInput, "destination", "Goa");
            String serviceType = getParam(request, jsonInput, "serviceType", "Flight");
            int days = parseDays(getParam(request, jsonInput, "duration", "5"));
            result = itineraryService.generateItinerary(destination, serviceType, days);
        }

        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("success", true);
        payload.put("mode", mode);
        payload.put("fallback", result.fallback());
        payload.put("model", result.model());
        payload.put("notice", result.notice());
        payload.put("content", result.content());

        response.setStatus(HttpServletResponse.SC_OK);
        response.getWriter().write(JsonUtil.toJsonObject(payload));
    }

    private Map<String, Object> readJsonBodyIfPresent(HttpServletRequest request) throws IOException {
        String contentType = request.getContentType();
        if (contentType == null || !contentType.toLowerCase().contains("application/json")) {
            return null;
        }
        StringBuilder sb = new StringBuilder();
        try (BufferedReader reader = request.getReader()) {
            String line;
            while ((line = reader.readLine()) != null) {
                sb.append(line);
            }
        }
        if (sb.isEmpty()) {
            return null;
        }
        try {
            return JsonUtil.parseObject(sb.toString());
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    private String getParam(HttpServletRequest request, Map<String, Object> jsonInput, String name, String defaultValue) {
        if (jsonInput != null && jsonInput.get(name) != null) {
            return jsonInput.get(name).toString().trim();
        }
        String param = request.getParameter(name);
        return (param != null && !param.isBlank()) ? param.trim() : defaultValue;
    }

    private int parseDays(String durationStr) {
        try {
            return Integer.parseInt(durationStr);
        } catch (NumberFormatException e) {
            return 5;
        }
    }

    private void writeJsonError(HttpServletResponse response, int status, String message) throws IOException {
        Map<String, Object> error = new LinkedHashMap<>();
        error.put("success", false);
        error.put("error", message);
        response.setStatus(status);
        response.getWriter().write(JsonUtil.toJsonObject(error));
    }
}
