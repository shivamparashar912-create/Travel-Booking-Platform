# Entity-Relationship Diagram (`travel_platform`)

```mermaid
erDiagram
    USERS ||--o{ LISTINGS : "manages (agent_id)"
    USERS ||--o{ BOOKINGS : "places (traveler_id)"
    LISTINGS ||--o{ BOOKINGS : "reserved in (listing_id)"

    USERS {
        int id PK "AUTO_INCREMENT"
        varchar name "NOT NULL"
        varchar email UK "NOT NULL, UNIQUE"
        varchar password "NOT NULL"
        enum role "admin | agent | traveler, DEFAULT traveler"
    }

    LISTINGS {
        int id PK "AUTO_INCREMENT"
        enum type "flight | hotel | car | homestay | train | bus | cab"
        varchar title "NOT NULL"
        text description "NOT NULL"
        decimal price "NOT NULL, CHECK >= 0"
        int agent_id FK "NOT NULL -> users.id"
        enum status "pending | approved | rejected, DEFAULT pending"
    }

    BOOKINGS {
        int id PK "AUTO_INCREMENT"
        int traveler_id FK "NOT NULL -> users.id"
        int listing_id FK "NOT NULL -> listings.id"
        datetime booking_date "NOT NULL, DEFAULT CURRENT_TIMESTAMP"
        enum status "confirmed | cancelled, DEFAULT confirmed"
    }
```

## Relationships & Constraints Summary

| Table | Primary Key | Unique / Check Constraints | Foreign Keys | Indexes |
| --- | --- | --- | --- | --- |
| `users` | `id` | `uk_users_email (email)` | — | `idx_users_role (role)` |
| `listings` | `id` | `chk_listings_price_non_negative (price >= 0)` | `fk_listings_agent (agent_id -> users.id)` | `idx_listings_type_status (type, status)`, `idx_listings_agent_id (agent_id)`, `idx_listings_price (price)` |
| `bookings` | `id` | — | `fk_bookings_traveler (traveler_id -> users.id)`, `fk_bookings_listing (listing_id -> listings.id)` | `idx_bookings_traveler_date (traveler_id, booking_date)`, `idx_bookings_listing_id (listing_id)`, `idx_bookings_status (status)` |
