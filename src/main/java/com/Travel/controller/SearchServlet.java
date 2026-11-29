package com.Travel.controller;

import com.Travel.service.SearchService;
import com.Travel.service.SearchService.SearchResult;
import com.Travel.util.JsonUtil;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import java.io.IOException;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Controller servlet handling travel search requests across flights, hotels,
 * homestays, trains, buses, and cabs, delegating catalog and availability logic
 * to {@link SearchService}.
 */
@WebServlet("/SearchServlet")
public class SearchServlet extends HttpServlet {

    private final SearchService searchService;

    /**
     * Default constructor used by the servlet container.
     */
    public SearchServlet() {
        this(new SearchService());
    }

    /**
     * Constructor allowing service injection for unit testing.
     *
     * @param searchService search service instance
     */
    public SearchServlet(SearchService searchService) {
        this.searchService = searchService;
    }

    /**
     * Handles GET search requests by delegating to {@link #doPost(HttpServletRequest, HttpServletResponse)}.
     *
     * @param request  the HTTP servlet request
     * @param response the HTTP servlet response
     * @throws ServletException if forwarding fails
     * @throws IOException      if an I/O error occurs
     */
    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response) throws ServletException, IOException {
        doPost(request, response);
    }

    /**
     * Processes authenticated travel search parameters and forwards matching listings to {@code results.jsp}.
     * Returns HTTP 401 JSON if no authenticated user session exists.
     *
     * @param request  the HTTP servlet request
     * @param response the HTTP servlet response
     * @throws ServletException if forwarding fails
     * @throws IOException      if an I/O error occurs
     */
    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response) throws ServletException, IOException {
        HttpSession session = request.getSession(false);
        if (session == null || session.getAttribute("loggedUser") == null) {
            response.setContentType("application/json");
            response.setCharacterEncoding("UTF-8");
            response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
            Map<String, Object> error = new LinkedHashMap<>();
            error.put("success", false);
            error.put("error", "Authentication required.");
            response.getWriter().write(JsonUtil.toJsonObject(error));
            return;
        }

        SearchResult result = searchService.search(
                request.getParameter("origin"),
                request.getParameter("destination"),
                request.getParameter("travelClass"),
                request.getParameter("serviceType"),
                request.getParameter("duration")
        );

        request.setAttribute("flights", result.listings());
        request.setAttribute("origin", result.origin());
        request.setAttribute("destination", result.destination());
        request.setAttribute("serviceType", result.serviceType());
        request.setAttribute("travelClass", result.travelClass());
        request.setAttribute("duration", result.duration());

        request.getRequestDispatcher("results.jsp").forward(request, response);
    }
}
