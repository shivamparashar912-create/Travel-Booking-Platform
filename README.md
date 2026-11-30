# Travel Booking Platform

A full-stack Jakarta Servlet, JSP, and MySQL web application for multi-mode travel search, AI-assisted trip itineraries with offline fallback, Razorpay-verified test checkout, and user trip history.

[Demo Video](https://drive.google.com/file/d/1qczChMV62M8ZoX_KcCcwmWqN1m9vYzWw/view?usp=drivesdk) | [Review 2 Report (PDF)](docs/Review2_TravelPlatform.pdf)

## Features

- **Email/Password Authentication & BCrypt Security:** Sign up and log in via `LoginServlet` and `UserService` with BCrypt password hashing (`jbcrypt`), automatic one-time hash upgrade for legacy plain-text accounts, client/server validation messages, and a live 4-tier password strength indicator (`Weak`, `Fair`, `Good`, `Strong`).
- **Verified Google Sign-In:** Server-side Google ID token verification via `GoogleTokenVerifier` against Google's `tokeninfo` endpoint (checking `aud`, `exp`, and `email_verified`) with session ID rotation on login.
- **Six-Mode Travel Search & Live Filtering:** Search across **Flights, Hotels, Homestays, Trains, Buses, and Cabs** (`SearchServlet` / `SearchService`), with client-side keyword search, min/max price range filters, price sorting, availability filtering, and `SOLD OUT` indicators on `results.jsp`.
- **Server-Side Gemini AI Itinerary & Chat Assistant:** `ItineraryServlet` and `ItineraryService` call the Gemini API via `java.net.http.HttpClient` using a configurable model name (`GEMINI_MODEL`) and automatically switch to built-in day-count-aware offline destination guides whenever the key is missing, invalid, or slow (with a 10-second browser abort timeout).
- **Verified Razorpay Checkout & Booking Persistence:** `PaymentServlet` and `RazorpayService` look up authoritative server-side item prices, create orders through the Razorpay Orders API, verify the `HMAC-SHA256` payment signature and paid amount against Razorpay's Payments API, and save confirmed bookings and transactions in MySQL.
- **Trip History & CSV Export:** Authenticated users can view their own trips and verified transactions in `dashboard.jsp` (`HistoryServlet`) and export them as `travel-history.csv` via `HistoryServlet?export=csv` with formula-injection neutralization (`CsvUtil`).
- **Responsive UI & Dark Mode:** Shared stylesheet (`css/style.css`) with Flexbox/Grid layouts for mobile (~375px), tablet, and desktop, inline loading states, and a header dark/light theme toggle persisted in `localStorage`.

## Tech Stack

| Layer | Technology |
| --- | --- |
| Language & Runtime | Java 17 (`maven.compiler.release=17`), tested on JDK 24 |
| Web Tier | Jakarta Servlet API 6.0, JSP, Apache Tomcat 10.1+ |
| Frontend | HTML5, CSS3 (CSS Variables, Flexbox, Grid), Vanilla JavaScript, Font Awesome |
| Database | MySQL 8+ via JDBC (`mysql-connector-j 8.0.33`) |
| Security & JSON | `jbcrypt 0.4`, `javax.crypto.Mac` (HMAC-SHA256), `Gson 2.11.0`, `JsonUtil`, `HtmlEscapeUtil` |
| External APIs | Google Gemini REST API, Google Identity Services, Razorpay Orders & Checkout |
| Build & Testing | Apache Maven 3.9+, JUnit `5.10.2`, Mockito `5.17.0`, Maven Surefire `3.2.5` |

## Architecture

The application follows a layered MVC flow (`Browser -> Servlet -> Service -> DAO -> MySQL`) alongside external service integrations handled strictly on the server side:

```text
Browser (login.jsp, dashboard.jsp, results.jsp + css/style.css + Fetch API)
   │
   ▼
Servlet / Controller Layer (com.Travel.controller)
   │  LoginServlet, LogoutServlet, SearchServlet, BookingServlet,
   │  PaymentServlet, HistoryServlet, ItineraryServlet
   ▼
Service Layer (com.Travel.service)
   │  UserService ──────────► GoogleTokenVerifier (oauth2.googleapis.com/tokeninfo)
   │  ItineraryService ─────► Gemini API (generativelanguage.googleapis.com) + Offline Fallback
   │  RazorpayService ──────► Razorpay Orders & Payments API (api.razorpay.com)
   │  SearchService, BookingService
   ▼
DAO Layer (com.Travel.dao & com.Travel.dao.impl)
   │  UserDAOImpl, BookingDAOImpl, TransactionDAOImpl
   ▼
MySQL 8+ (travel_platform via DBConnection + AppConfig)
```

## Project Structure

```text
Travel-Booking-Platform/
├── database/
│   ├── ER_diagram.md
│   └── schema.sql
├── docs/
│   └── TEST_CASES.md
├── src/
│   ├── main/
│   │   ├── java/com/Travel/
│   │   │   ├── config/
│   │   │   │   ├── AppConfig.java
│   │   │   │   └── DBConnection.java
│   │   │   ├── controller/
│   │   │   │   ├── BookingServlet.java
│   │   │   │   ├── HistoryServlet.java
│   │   │   │   ├── ItineraryServlet.java
│   │   │   │   ├── LoginServlet.java
│   │   │   │   ├── LogoutServlet.java
│   │   │   │   ├── PaymentServlet.java
│   │   │   │   └── SearchServlet.java
│   │   │   ├── dao/
│   │   │   │   ├── impl/
│   │   │   │   │   ├── BookingDAOImpl.java
│   │   │   │   │   ├── TransactionDAOImpl.java
│   │   │   │   │   └── UserDAOImpl.java
│   │   │   │   ├── BookingDAO.java
│   │   │   │   ├── TransactionDAO.java
│   │   │   │   └── UserDAO.java
│   │   │   ├── exception/
│   │   │   │   ├── AuthenticationException.java
│   │   │   │   ├── BookingException.java
│   │   │   │   ├── DataAccessException.java
│   │   │   │   ├── DuplicateUserException.java
│   │   │   │   ├── TravelPlatformException.java
│   │   │   │   └── ValidationException.java
│   │   │   ├── model/
│   │   │   │   ├── Booking.java
│   │   │   │   ├── Flight.java
│   │   │   │   ├── Transaction.java
│   │   │   │   └── User.java
│   │   │   ├── service/
│   │   │   │   ├── BookingService.java
│   │   │   │   ├── ItineraryService.java
│   │   │   │   ├── RazorpayService.java
│   │   │   │   ├── SearchService.java
│   │   │   │   └── UserService.java
│   │   │   └── util/
│   │   │       ├── CsvUtil.java
│   │   │       ├── GoogleTokenVerifier.java
│   │   │       ├── HtmlEscapeUtil.java
│   │   │       ├── JsonUtil.java
│   │   │       ├── PasswordUtil.java
│   │   │       └── Validator.java
│   │   ├── resources/
│   │   │   └── config.example.properties
│   │   └── webapp/
│   │       ├── css/
│   │       │   └── style.css
│   │       ├── WEB-INF/
│   │       │   └── web.xml
│   │       ├── dashboard.jsp
│   │       ├── index.jsp
│   │       ├── login.jsp
│   │       └── results.jsp
│   └── test/
│       └── java/com/Travel/
│           ├── controller/
│           │   ├── ServletSecurityTest.java
│           │   └── TransactionHistoryTest.java
│           ├── service/
│           │   ├── BookingAvailabilityTest.java
│           │   ├── ItineraryServiceTest.java
│           │   ├── RazorpayServiceTest.java
│           │   └── UserServiceTest.java
│           └── util/
│               └── ValidatorTest.java
└── pom.xml
```

## Database Design

The MySQL database `travel_platform` enforces primary keys, foreign keys, `UNIQUE` email constraints, `CHECK` constraints on non-negative prices/amounts, and query indexes across four tables:

| Table | Purpose |
| --- | --- |
| `users` | Stores registered traveler, agent, and admin accounts (`id`, `name`, `email`, BCrypt `password`, `role`). |
| `listings` | Stores travel inventory items (`flight`, `hotel`, `car`, `homestay`, `train`, `bus`, `cab`), prices, agent ownership, and approval status. |
| `bookings` | Links travelers (`users.id`) and listings (`listings.id`) with `booking_date` and booking `status` (`confirmed` / `cancelled`). |
| `transactions` | Records verified Razorpay payments (`razorpay_order_id`, `razorpay_payment_id`, `item_name`, `amount`, `currency`, `status`, `created_at`) linked to `users.id` and `bookings.id`. |

- Schema SQL: [`database/schema.sql`](database/schema.sql)
- Entity-Relationship Diagram: [`database/ER_diagram.md`](database/ER_diagram.md)

## Prerequisites

- **JDK:** 17 or higher (compiled with `maven.compiler.release=17`)
- **Maven:** Apache Maven 3.9+
- **Database:** MySQL Server 8.0+
- **Application Server:** Apache Tomcat 10.1+ (Jakarta Servlet 6.0)

## Setup and Run

1. **Clone the repository:**

   ```bash
   git clone https://github.com/shivamparashar912-create/Travel-Booking-Platform.git
   cd Travel-Booking-Platform
   ```

2. **Create the `travel_platform` database and load `schema.sql`:**

   ```bash
   mysql -u root -p -e "CREATE DATABASE IF NOT EXISTS travel_platform;"
   mysql -u root -p travel_platform < database/schema.sql
   ```

3. **Create and fill `config.properties`:**

   ```bash
   cp src/main/resources/config.example.properties src/main/resources/config.properties
   ```

   Edit `src/main/resources/config.properties` with your local MySQL, Razorpay, Google, and optional Gemini values (see [Configuration](#configuration)).

4. **Build the WAR package:**

   ```bash
   mvn clean package
   ```

   This runs the unit test suite and builds `target/Travel-Booking-Platform-1.0-SNAPSHOT.war`.

5. **Deploy to Tomcat as `ROOT.war` (macOS example):**

   ```bash
   rm -rf /opt/homebrew/opt/tomcat/libexec/webapps/ROOT*
   cp target/Travel-Booking-Platform-1.0-SNAPSHOT.war /opt/homebrew/opt/tomcat/libexec/webapps/ROOT.war
   /opt/homebrew/opt/tomcat/libexec/bin/catalina.sh start
   ```

6. **Open the application:**

   Navigate to [http://localhost:8080](http://localhost:8080).

## Configuration

`AppConfig` loads settings from `src/main/resources/config.properties` (or an external file at `TRAVEL_CONFIG_PATH` / `CONFIG_FILE`) and allows process environment variables to override any key.

| Config Key | Required | Purpose |
| --- | --- | --- |
| `DB_URL` | Yes | MySQL JDBC connection URL for `travel_platform`. |
| `DB_USER` | Yes | MySQL database username. |
| `DB_PASSWORD` | Yes | MySQL database password. |
| `GEMINI_API_KEY` | Optional | Google Gemini API key; if omitted or invalid, `ItineraryService` serves built-in offline itineraries and chat fallback. |
| `GEMINI_MODEL` | Optional | Gemini model ID (defaults to `gemini-2.5-flash` when unset). |
| `RAZORPAY_KEY_ID` | Required for Checkout | Razorpay public Test Key ID used by `RazorpayService` and Razorpay Checkout. |
| `RAZORPAY_KEY_SECRET` | Required for Checkout | Razorpay secret key used for Orders/Payments API auth and `HMAC-SHA256` signature verification. |
| `GOOGLE_CLIENT_ID` | Required for Google Sign-In | Google OAuth Client ID matched against the `aud` claim in `GoogleTokenVerifier`. |

## Testing

Run the automated JUnit 5 + Mockito test suite:

```bash
mvn test
```

The test suite contains **18 unit tests** across 7 test classes:

- `ValidatorTest` (3 tests): email validation, password strength rules, required fields, and password strength scoring.
- `UserServiceTest` (2 tests): BCrypt password hashing on registration and one-time legacy plain-text password migration on login.
- `BookingAvailabilityTest` (3 tests): sold-out flight rejection, capacity bounds, and keyword/price-range listing filtering.
- `RazorpayServiceTest` (2 tests): server-side order pricing, valid `HMAC-SHA256` signature + verified payment amount check, and rejection of tampered signatures or underpaid amounts.
- `TransactionHistoryTest` (2 tests): user-scoped JSON history and `HistoryServlet?export=csv` export with authentication enforcement and CSV formula escaping.
- `ServletSecurityTest` (4 tests): HTTP 401 session checks on `ItineraryServlet` and `SearchServlet`, ignoring client `amount` in `PaymentServlet`, offline HTTP 200 JSON from `ItineraryServlet`, and preserving the signup tab on server validation errors.
- `ItineraryServiceTest` (2 tests): mocked Gemini HTTP failure fallback and day-count-specific offline itineraries without an API key.

Manual QA checklist: [`docs/TEST_CASES.md`](docs/TEST_CASES.md)

![Unit Test Run](docs/screenshots/tests.png)

## Screenshots

### Login & Sign-Up
![Login Page](docs/screenshots/login.png)

### Dashboard & Search
![Dashboard Page](docs/screenshots/dashboard.png)

### Search Results, Filters & AI Itinerary
![Results Page](docs/screenshots/results.png)

### Razorpay Checkout
![Razorpay Payment](docs/screenshots/payment.png)

### Verified Payment Confirmation
![Payment Success](docs/screenshots/payment-success.png)

### My Trips & Transaction History
![Trip and Transaction History](docs/screenshots/history.png)

### Mobile Responsive View
![Mobile Responsive View](docs/screenshots/mobile.png)

### Database Tables
![MySQL Tables](docs/screenshots/tables.png)

## Team and Contributions

| Name | GitHub Username | Role | Contributions |
| --- | --- | --- | --- |
| Shivam Sharma | `shivamparashar912-create` | `<ROLE>` | Core architecture, `AppConfig`, BCrypt & Google ID token authentication, `RazorpayService` server verification, server-side Gemini `ItineraryServlet` + offline fallback |
| Sahil Singh | `<GITHUB_USERNAME>` | `<ROLE>` | MySQL schema (`database/schema.sql`), ER diagram (`database/ER_diagram.md`), DAO interfaces & JDBC implementations (`UserDAOImpl`, `BookingDAOImpl`, `TransactionDAOImpl`) |
| Khushi Joshi | `<GITHUB_USERNAME>` | `<ROLE>` | Responsive UI (`css/style.css`), dark mode toggle, JSP updates (`login.jsp`, `dashboard.jsp`, `results.jsp`), client-side validation & filters |
| Krish Yadav | `<GITHUB_USERNAME>` | `<ROLE>` | Service layer validation (`Validator`), CSV export (`CsvUtil`), JUnit 5 & Mockito unit tests, and manual QA test cases (`docs/TEST_CASES.md`) |

## Known Limitations and Future Scope

### Known Limitations
- **Demo-Only Signup OTP:** The mobile OTP flow on `login.jsp` is simulated in browser JavaScript for demonstration rather than backed by a live SMS gateway.
- **No Anti-CSRF Tokens:** State-changing POST requests rely on `HttpSession` authentication and do not currently validate per-request CSRF tokens.
- **Sample Listing Data on Results Page:** `results.jsp` renders its interactive filterable inventory from an in-page sample catalog (backed by matching server-side price validation in `SearchService`) rather than querying the MySQL `listings` table dynamically.

### Future Scope
- Serve `results.jsp` and `SearchService` directly from live MySQL `listings` rows with agent CRUD management.
- Add per-session anti-CSRF synchronizer tokens to all POST forms and fetch endpoints.
- Integrate a real SMS/email OTP provider for signup verification and booking confirmation receipts.
- Add end-to-end integration tests using an embedded/test MySQL instance.
