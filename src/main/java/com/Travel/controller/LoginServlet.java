package com.Travel.controller;

import com.Travel.config.DBConnection;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import java.io.IOException;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Handles user authentication requests including login, sign-up, and Google sign-in.
 */
@WebServlet("/LoginServlet")
public class LoginServlet extends HttpServlet {

    private static final Logger LOGGER = Logger.getLogger(LoginServlet.class.getName());

    /**
     * Processes login, signup, and Google authentication form submissions.
     *
     * @param request  the HTTP servlet request
     * @param response the HTTP servlet response
     * @throws ServletException if forwarding fails
     * @throws IOException      if an I/O error occurs during redirect or forward
     */
    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response) throws ServletException, IOException {
        String action = request.getParameter("action");
        String email = request.getParameter("email");
        String password = request.getParameter("password");
        HttpSession session = request.getSession();

        try (Connection conn = DBConnection.getConnection()) {
            if ("SIGNUP".equals(action)) {
                handleSignup(conn, email, password, session, request, response);
            } else if ("LOGIN".equals(action)) {
                handleLogin(conn, email, password, session, request, response);
            } else if ("GOOGLE".equals(action)) {
                handleGoogleLogin(conn, email, session, response);
            } else {
                request.setAttribute("errorMessage", "Invalid authentication action.");
                request.getRequestDispatcher("login.jsp").forward(request, response);
            }
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "Database error during authentication", e);
            request.setAttribute("errorMessage", "Authentication service unavailable. Please check database configuration.");
            request.getRequestDispatcher("login.jsp").forward(request, response);
        }
    }

    private void handleSignup(Connection conn, String email, String password, HttpSession session,
                              HttpServletRequest request, HttpServletResponse response)
            throws SQLException, ServletException, IOException {
        try (PreparedStatement checkStmt = conn.prepareStatement("SELECT id FROM users WHERE email = ?")) {
            checkStmt.setString(1, email);
            try (ResultSet rs = checkStmt.executeQuery()) {
                if (rs.next()) {
                    request.setAttribute("errorMessage", "Error: Email ID already exists! Please go to Login.");
                    request.getRequestDispatcher("login.jsp").forward(request, response);
                    return;
                }
            }
        }

        try (PreparedStatement insertStmt = conn.prepareStatement(
                "INSERT INTO users (name, email, password) VALUES (?, ?, ?)")) {
            insertStmt.setString(1, "Traveler");
            insertStmt.setString(2, email);
            insertStmt.setString(3, password);
            insertStmt.executeUpdate();
        }

        session.setAttribute("loggedUser", email);
        response.sendRedirect("dashboard.jsp");
    }

    private void handleLogin(Connection conn, String email, String password, HttpSession session,
                             HttpServletRequest request, HttpServletResponse response)
            throws SQLException, ServletException, IOException {
        try (PreparedStatement loginStmt = conn.prepareStatement(
                "SELECT id FROM users WHERE email = ? AND password = ?")) {
            loginStmt.setString(1, email);
            loginStmt.setString(2, password);
            try (ResultSet rs = loginStmt.executeQuery()) {
                if (rs.next()) {
                    session.setAttribute("loggedUser", email);
                    response.sendRedirect("dashboard.jsp");
                } else {
                    request.setAttribute("errorMessage", "Error: Invalid email/password, or user does not exist. Sign up first!");
                    request.getRequestDispatcher("login.jsp").forward(request, response);
                }
            }
        }
    }

    private void handleGoogleLogin(Connection conn, String email, HttpSession session, HttpServletResponse response)
            throws SQLException, IOException {
        boolean exists;
        try (PreparedStatement checkStmt = conn.prepareStatement("SELECT id FROM users WHERE email = ?")) {
            checkStmt.setString(1, email);
            try (ResultSet rs = checkStmt.executeQuery()) {
                exists = rs.next();
            }
        }

        if (!exists) {
            try (PreparedStatement insertStmt = conn.prepareStatement(
                    "INSERT INTO users (name, email, password) VALUES (?, ?, ?)")) {
                insertStmt.setString(1, "Google User");
                insertStmt.setString(2, email);
                insertStmt.setString(3, "GOOGLE_AUTH_SSO");
                insertStmt.executeUpdate();
            }
        }
        session.setAttribute("loggedUser", email);
        response.sendRedirect("dashboard.jsp");
    }
}
