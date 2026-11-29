# Project
Java web app "Travel Booking Platform": Jakarta Servlets (Tomcat 10.1+), JSP, MySQL via JDBC, Maven.
Package root: com.Travel (config, controller, dao, model). DB name: travel_platform.
Features: email/password login, Google sign-in, Gemini AI itinerary with offline fallback,
Razorpay test payments, transaction history, multi-mode travel search.

# Known problems to fix
- Gemini API key and call are in browser JavaScript inside dashboard.jsp and results.jsp.
- Passwords stored and compared in plain text.
- login.jsp sends a hidden password "GOOGLE_SSO_BYPASS" for Google sign-in (auth bypass).
- DB credentials hardcoded in both DBUtil.java and LoginServlet.java; LoginServlet bypasses UserDAO.
- Payments are not verified server-side. No service layer, util package, schema.sql or tests.

# Grading rubric (Review 2)
- Code Quality & Testing: 10 (clean, modular, commented code; unit tests)
- Teamwork & Collaboration: 5
- Innovation / Extra Effort: 2
Also assessed: project structure, DB design, JDBC connectivity, UI/UX and responsiveness.

# Rules
- No hardcoded secrets. Use config.properties (ignored by git) loaded by AppConfig; commit only config.example.properties.
- Layers: servlet (controller) -> service -> dao -> MySQL. Servlets only handle request/response.
- PreparedStatement and try-with-resources everywhere. Javadoc on every class and public method.
- Compile with maven.compiler.release 17 (my JDK is 24). Use JUnit 5.10.2 and Mockito 5.17.0.
- Keep existing features working. Make small changes and explain each.
- After changes run `mvn clean package -DskipTests`. Never delete files without asking me.
