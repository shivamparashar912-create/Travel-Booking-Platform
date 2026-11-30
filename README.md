# Travel Booking Platform

## Overview

Travel Booking Platform is a full-stack Java web application built with Jakarta Servlets, JSP, and MySQL (JDBC). It provides a unified travel portal for searching across six travel modes (Flights, Hotels, Homestays, Trains, Buses, and Cabs), generating AI-powered multi-day itineraries with an offline fallback, completing Razorpay test payments with server-side verification, and viewing booking and transaction history.

## Features

- **Authentication & Account Security:** Email/password login and signup with BCrypt password hashing (`jbcrypt`), automatic one-time migration of legacy plain-text passwords, server-side Google Sign-In ID token verification (`oauth2.googleapis.com/tokeninfo`), client and server validation messages, live password strength indicator, and session-protected servlets.
- **Multi-Mode Travel Search & Filters:** Search across Flights, Hotels, Homestays, Trains, Buses, and Cabs with live keyword search, min/max price range filtering, price sorting, and availability filtering.
- **Server-Side Gemini AI Itinerary & Chat Assistant:** `ItineraryServlet` proxies requests to the Google Gemini API on the server using `java.net.http.HttpClient` and automatically falls back to built-in day-count-aware offline destination guides (with a 10-second client timeout) if the API key is missing, invalid, or slow.
- **Verified Razorpay Checkout:** Server-side order creation using authoritative server pricing (`PaymentServlet` / `RazorpayService`), HMAC-SHA256 signature verification, and Razorpay payment amount validation before persisting confirmed transactions in MySQL.
- **Trip History & CSV Export:** Authenticated users can inspect their saved bookings and verified payment records via `HistoryServlet` and export them with **Download CSV** (`HistoryServlet?export=csv`).
- **Responsive UI & Dark Mode:** Shared stylesheet (`css/style.css`) with CSS variables, a header dark mode toggle persisted in `localStorage`, Flexbox/Grid mobile-to-desktop layouts, inline validation, and loading indicators.

## Tech Stack

- **Backend:** Java 17+, Jakarta Servlet API 6.0 (`Tomcat 10.1+`), `java.net.http.HttpClient`
- **Frontend:** JSP, HTML5, CSS3, Vanilla JavaScript, Font Awesome
- **Database:** MySQL 8+ via JDBC (`mysql-connector-j 8.0.33`)
- **Security & Utilities:** `jbcrypt 0.4`, `Gson 2.11.0`, HMAC-SHA256 (`javax.crypto.Mac`)
- **APIs:** Google Gemini API, Google Identity Services, Razorpay Orders & Checkout
- **Build & Testing:** Apache Maven, JUnit `5.10.2`, Mockito `5.17.0`, Maven Surefire `3.2.5`

## Architecture

The application follows a strict layered MVC architecture where servlets handle only HTTP request/response mapping and delegate business logic and persistence downward:

```text
Browser (JSP + Fetch API + css/style.css)
   │
   ▼
Servlet / Controller Layer (com.Travel.controller)
   │  LoginServlet, LogoutServlet, SearchServlet,
   │  BookingServlet, PaymentServlet, HistoryServlet, ItineraryServlet
   ▼
Service Layer (com.Travel.service)
   │  UserService, SearchService, BookingService,
   │  RazorpayService, ItineraryService
   ▼
DAO Layer (com.Travel.dao & com.Travel.dao.impl)
   │  UserDAO / UserDAOImpl, BookingDAO / BookingDAOImpl,
   │  TransactionDAO / TransactionDAOImpl
   ▼
MySQL Database (travel_platform via DBConnection + AppConfig)
```

## Folder Structure

```text
Travel-Booking-Platform/
├── database/
│   ├── ER_diagram.md                 # Mermaid Entity-Relationship diagram
│   └── schema.sql                    # MySQL schema, constraints, indexes, seed data
├── docs/
│   └── TEST_CASES.md                 # Manual QA checklist across all features
├── src/
│   ├── main/
│   │   ├── java/com/Travel/
│   │   │   ├── config/               # AppConfig, DBConnection
│   │   │   ├── controller/           # Jakarta Servlets
│   │   │   ├── dao/                  # DAO interfaces & JDBC implementations (dao/impl)
│   │   │   ├── exception/            # Custom domain & data access exceptions
│   │   │   ├── model/                # User, Booking, Transaction, Flight
│   │   │   ├── service/              # Business logic & external API integrations
│   │   │   └── util/                 # Validator, PasswordUtil, CsvUtil, JsonUtil, HtmlEscapeUtil, GoogleTokenVerifier
│   │   ├── resources/
│   │   │   └── config.example.properties
│   │   └── webapp/
│   │       ├── css/style.css         # Shared responsive stylesheet
│   │       ├── WEB-INF/web.xml
│   │       ├── index.jsp
│   │       ├── login.jsp
│   │       ├── dashboard.jsp
│   │       └── results.jsp
│   └── test/java/com/Travel/         # JUnit 5 & Mockito unit tests
├── pom.xml
└── README.md
```

## Prerequisites

- **JDK:** Version 17 or higher (compiles with `maven.compiler.release=17`; tested on JDK 24)
- **Application Server:** Apache Tomcat 10.1+ (Jakarta EE 10 / `jakarta.servlet.*`)
- **Database:** MySQL Server 8.0+
- **Build Tool:** Apache Maven 3.9+

## Database Setup

Initialize the `travel_platform` schema, constraints, indexes, and sample seed rows using `database/schema.sql`:

```bash
mysql -u root -p < database/schema.sql
```

You can also view the table relationships and constraint summary in [`database/ER_diagram.md`](database/ER_diagram.md).

## Configuration

Secrets and environment settings are loaded by `AppConfig` from `config.properties` (git-ignored) or process environment variables. Never commit `config.properties` or real API keys.

1. Copy the example configuration file:

   ```bash
   cp src/main/resources/config.example.properties src/main/resources/config.properties
   ```

2. Edit `src/main/resources/config.properties` and fill in your values:

   ```properties
   DB_URL=jdbc:mysql://localhost:3306/travel_platform?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC
   DB_USER=your_db_username
   DB_PASSWORD=your_db_password

   GEMINI_API_KEY=your_gemini_api_key
   GEMINI_MODEL=gemini-2.5-flash

   RAZORPAY_KEY_ID=your_razorpay_key_id
   RAZORPAY_KEY_SECRET=your_razorpay_key_secret

   GOOGLE_CLIENT_ID=your_google_client_id.apps.googleusercontent.com
   ```

> **Tip:** You can also point `TRAVEL_CONFIG_PATH` (or `CONFIG_FILE`) to an external properties file outside the WAR, or override any key via environment variables.

## Build and Deploy (Tomcat on macOS)

1. **Build the WAR package:**

   ```bash
   mvn clean package -DskipTests
   ```

   This produces `target/Travel-Booking-Platform-1.0-SNAPSHOT.war`.

2. **Deploy to Apache Tomcat 10.1+ on macOS:**

   If Tomcat is installed via Homebrew (`brew install tomcat`) or downloaded to `~/apache-tomcat-10.1.x`:

   ```bash
   # Example using Homebrew Tomcat on Apple Silicon
   cp target/Travel-Booking-Platform-1.0-SNAPSHOT.war /opt/homebrew/opt/tomcat/libexec/webapps/travel.war

   # Start Tomcat
   /opt/homebrew/opt/tomcat/libexec/bin/catalina.sh start
   ```

   *(If you use an extracted Tomcat archive, copy the WAR into `<TOMCAT_HOME>/webapps/travel.war` and run `<TOMCAT_HOME>/bin/catalina.sh start`.)*

3. **Open in Browser:**

   Visit `http://localhost:8080/travel/` (or `http://localhost:8080/` if deployed as `ROOT.war` or via IntelliJ IDEA exploded WAR).

## How to Run Tests

Run the JUnit 5 and Mockito unit test suite:

```bash
mvn test
```

The test suite includes 18 JUnit 5 & Mockito unit tests covering input validation & password strength scoring (`ValidatorTest`), BCrypt password hashing and legacy password upgrade (`UserServiceTest`), sold-out flight/booking availability and keyword/price-range filtering (`BookingAvailabilityTest`), Razorpay server pricing & HMAC-SHA256 verification (`RazorpayServiceTest`), user-scoped transaction history & CSV export (`TransactionHistoryTest`), servlet session/validation checks (`ServletSecurityTest`), and mocked Gemini HTTP failure & no-key offline fallback (`ItineraryServiceTest`). Manual test steps are documented in [`docs/TEST_CASES.md`](docs/TEST_CASES.md).

## Screenshots

| Page | Preview |
| --- | --- |
| Login & Sign-Up | `![Login Page](docs/screenshots/login-placeholder.png)` |
| Dashboard & AI Chat | `![Dashboard Page](docs/screenshots/dashboard-placeholder.png)` |
| Search Results & Checkout | `![Results Page](docs/screenshots/results-placeholder.png)` |
| Mobile Responsive View (375px) | `![Mobile View](docs/screenshots/mobile-placeholder.png)` |

## Team and Contributions

| Team Member | Role | Contributions |
| --- | --- | --- |
| Team Member 1 (Placeholder) | Backend & Security | Configuration (`AppConfig`), BCrypt auth, Google ID token verification, Razorpay verification |
| Team Member 2 (Placeholder) | Database & Services | MySQL schema (`schema.sql`), ER diagram, DAOs, service layer refactoring |
| Team Member 3 (Placeholder) | Frontend & Responsive UI | Shared `css/style.css`, JSP updates, client-side validation & loading states |
| Team Member 4 (Placeholder) | AI Integration & Testing | Server-side Gemini `ItineraryServlet`, offline fallback, JUnit 5 & Mockito tests |

## Known Limitations

- **Client-Side Catalog Display on Results Page:** `results.jsp` still renders its interactive filterable list from an in-page JavaScript dataset rather than rendering the `listings` table rows directly from MySQL.
- **Simulated Signup OTP:** The mobile OTP verification step on `login.jsp` is a local demo simulation rather than an integrated SMS gateway.
- **External API Dependencies:** Live AI itineraries/chat require a valid `GEMINI_API_KEY` (otherwise deterministic offline guides are used), and live test checkouts require valid `RAZORPAY_KEY_ID` and `RAZORPAY_KEY_SECRET` credentials.
