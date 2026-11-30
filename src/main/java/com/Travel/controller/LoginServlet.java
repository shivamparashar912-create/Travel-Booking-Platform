package com.Travel.controller;

import com.Travel.exception.AuthenticationException;
import com.Travel.exception.DataAccessException;
import com.Travel.exception.DuplicateUserException;
import com.Travel.exception.ValidationException;
import com.Travel.model.User;
import com.Travel.service.UserService;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import java.io.IOException;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Controller servlet handling login, sign-up, and Google sign-in HTTP requests,
 * delegating validation and persistence to {@link UserService}.
 */
@WebServlet("/LoginServlet")
public class LoginServlet extends HttpServlet {

    private static final Logger LOGGER = Logger.getLogger(LoginServlet.class.getName());

    private final UserService userService;

    /**
     * Default constructor used by the servlet container.
     */
    public LoginServlet() {
        this(new UserService());
    }

    /**
     * Constructor allowing service injection for unit testing.
     *
     * @param userService user service instance
     */
    public LoginServlet(UserService userService) {
        this.userService = userService;
    }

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
        String name = request.getParameter("name");
        String email = request.getParameter("email");
        String password = request.getParameter("password");
        String idToken = request.getParameter("idToken");
        String activeTab = "SIGNUP".equals(action) ? "signup" : "login";

        try {
            User user;
            if ("SIGNUP".equals(action)) {
                user = userService.register(name, email, password);
            } else if ("LOGIN".equals(action)) {
                user = userService.login(email, password);
            } else if ("GOOGLE".equals(action)) {
                user = userService.loginWithGoogle(idToken);
            } else {
                forwardWithError(request, response, "Invalid authentication action.", activeTab, email);
                return;
            }

            HttpSession session = request.getSession(true);
            if (!session.isNew()) {
                request.changeSessionId();
            }
            session.setAttribute("loggedUser", user.getEmail());
            response.sendRedirect("dashboard.jsp");
        } catch (ValidationException | DuplicateUserException | AuthenticationException e) {
            forwardWithError(request, response, e.getMessage(), activeTab, email);
        } catch (DataAccessException e) {
            LOGGER.log(Level.SEVERE, "Database error during authentication", e);
            forwardWithError(request, response,
                    "Authentication service unavailable. Please check database configuration.", activeTab, email);
        }
    }

    private void forwardWithError(HttpServletRequest request, HttpServletResponse response,
                                  String message, String activeTab, String submittedEmail)
            throws ServletException, IOException {
        request.setAttribute("errorMessage", message);
        request.setAttribute("activeTab", activeTab);
        if (submittedEmail != null) {
            request.setAttribute("submittedEmail", submittedEmail);
        }
        request.getRequestDispatcher("login.jsp").forward(request, response);
    }
}
