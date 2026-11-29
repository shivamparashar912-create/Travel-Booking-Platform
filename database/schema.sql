-- Travel Booking Platform Database Schema
-- Compatible with MySQL 8.0+

CREATE DATABASE IF NOT EXISTS `travel_platform`
  CHARACTER SET utf8mb4
  COLLATE utf8mb4_unicode_ci;

USE `travel_platform`;

-- ---------------------------------------------------------------------------
-- Table: users
-- ---------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS `users` (
  `id` INT NOT NULL AUTO_INCREMENT,
  `name` VARCHAR(100) NOT NULL,
  `email` VARCHAR(100) NOT NULL,
  `password` VARCHAR(255) NOT NULL,
  `role` ENUM('admin', 'agent', 'traveler') NOT NULL DEFAULT 'traveler',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_users_email` (`email`),
  KEY `idx_users_role` (`role`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ---------------------------------------------------------------------------
-- Table: listings
-- ---------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS `listings` (
  `id` INT NOT NULL AUTO_INCREMENT,
  `type` ENUM('flight', 'hotel', 'car', 'homestay', 'train', 'bus', 'cab') NOT NULL,
  `title` VARCHAR(255) NOT NULL,
  `description` TEXT NOT NULL,
  `price` DECIMAL(10, 2) NOT NULL,
  `agent_id` INT NOT NULL,
  `status` ENUM('pending', 'approved', 'rejected') NOT NULL DEFAULT 'pending',
  PRIMARY KEY (`id`),
  KEY `idx_listings_type_status` (`type`, `status`),
  KEY `idx_listings_agent_id` (`agent_id`),
  KEY `idx_listings_price` (`price`),
  CONSTRAINT `chk_listings_price_non_negative` CHECK (`price` >= 0),
  CONSTRAINT `fk_listings_agent`
    FOREIGN KEY (`agent_id`) REFERENCES `users` (`id`)
    ON DELETE RESTRICT
    ON UPDATE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ---------------------------------------------------------------------------
-- Table: bookings
-- ---------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS `bookings` (
  `id` INT NOT NULL AUTO_INCREMENT,
  `traveler_id` INT NOT NULL,
  `listing_id` INT NOT NULL,
  `booking_date` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `status` ENUM('confirmed', 'cancelled') NOT NULL DEFAULT 'confirmed',
  PRIMARY KEY (`id`),
  KEY `idx_bookings_traveler_date` (`traveler_id`, `booking_date`),
  KEY `idx_bookings_listing_id` (`listing_id`),
  KEY `idx_bookings_status` (`status`),
  CONSTRAINT `fk_bookings_traveler`
    FOREIGN KEY (`traveler_id`) REFERENCES `users` (`id`)
    ON DELETE RESTRICT
    ON UPDATE CASCADE,
  CONSTRAINT `fk_bookings_listing`
    FOREIGN KEY (`listing_id`) REFERENCES `listings` (`id`)
    ON DELETE RESTRICT
    ON UPDATE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ---------------------------------------------------------------------------
-- Table: transactions
-- ---------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS `transactions` (
  `id` INT NOT NULL AUTO_INCREMENT,
  `booking_id` INT NULL,
  `user_id` INT NOT NULL,
  `razorpay_order_id` VARCHAR(100) NOT NULL,
  `razorpay_payment_id` VARCHAR(100) NOT NULL,
  `item_name` VARCHAR(255) NOT NULL,
  `amount` DECIMAL(10, 2) NOT NULL,
  `currency` VARCHAR(10) NOT NULL DEFAULT 'INR',
  `status` ENUM('created', 'success', 'failed') NOT NULL DEFAULT 'success',
  `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_transactions_payment_id` (`razorpay_payment_id`),
  KEY `idx_transactions_order_id` (`razorpay_order_id`),
  KEY `idx_transactions_user_created` (`user_id`, `created_at`),
  KEY `idx_transactions_booking_id` (`booking_id`),
  CONSTRAINT `chk_transactions_amount_non_negative` CHECK (`amount` >= 0),
  CONSTRAINT `fk_transactions_user`
    FOREIGN KEY (`user_id`) REFERENCES `users` (`id`)
    ON DELETE RESTRICT
    ON UPDATE CASCADE,
  CONSTRAINT `fk_transactions_booking`
    FOREIGN KEY (`booking_id`) REFERENCES `bookings` (`id`)
    ON DELETE SET NULL
    ON UPDATE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ---------------------------------------------------------------------------
-- Sample Seed Data (idempotent; placeholder password hashes only)
-- ---------------------------------------------------------------------------
INSERT IGNORE INTO `users` (`id`, `name`, `email`, `password`, `role`) VALUES
  (1, 'Platform Admin', 'admin@travelplatform.local', 'PLACEHOLDER_HASH_ADMIN', 'admin'),
  (2, 'Skyline Travels Agent', 'agent@travelplatform.local', 'PLACEHOLDER_HASH_AGENT', 'agent'),
  (3, 'Aarav Mehta', 'aarav.mehta@travelplatform.local', 'PLACEHOLDER_HASH_TRAVELER_1', 'traveler'),
  (4, 'Priya Nair', 'priya.nair@travelplatform.local', 'PLACEHOLDER_HASH_TRAVELER_2', 'traveler');

INSERT IGNORE INTO `listings` (`id`, `type`, `title`, `description`, `price`, `agent_id`, `status`) VALUES
  (1, 'flight', 'Vistara Airlines UK-988 (Delhi to Goa)', '08:30 AM - 11:00 AM, Non-Stop Economy', 5400.00, 2, 'approved'),
  (2, 'flight', 'IndiGo 6E-554 (Delhi to Goa)', '04:00 PM - 06:15 PM, Non-Stop Economy', 3900.00, 2, 'approved'),
  (3, 'hotel', 'Taj Exotica Resort, Goa', '5-Star Beachfront Luxury Resort with Breakfast', 15400.00, 2, 'approved'),
  (4, 'homestay', 'Baga Beachfront Villa', 'Entire 2BHK Villa near Baga Beach', 4500.00, 2, 'approved'),
  (5, 'train', 'Rajdhani Express (1AC / 2AC)', 'Fastest Overnight AC Express', 2800.00, 2, 'approved'),
  (6, 'bus', 'Volvo Multi-Axle AC Sleeper', 'Overnight AC Sleeper with WiFi', 1800.00, 2, 'approved'),
  (7, 'cab', 'Intercity Sedan Transfer', 'Private AC Sedan Airport/City Transfer', 1200.00, 2, 'approved');

INSERT IGNORE INTO `bookings` (`id`, `traveler_id`, `listing_id`, `booking_date`, `status`) VALUES
  (1, 3, 1, '2026-10-15 09:30:00', 'confirmed'),
  (2, 3, 3, '2026-10-15 09:35:00', 'confirmed'),
  (3, 4, 2, '2026-10-16 14:10:00', 'cancelled');
