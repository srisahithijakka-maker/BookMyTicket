-- ============================================================================
-- EVENT TICKET BOOKING SYSTEM - DATABASE SCHEMA
-- Course: Database Management Systems (DBMS)
-- Description: Complete schema with constraints, triggers, and views
-- ============================================================================

-- Drop existing objects if they exist (for clean re-runs)
DROP TRIGGER IF EXISTS update_booking_total;
DROP VIEW IF EXISTS revenue_per_event;
DROP VIEW IF EXISTS available_seats_per_event;
DROP TABLE IF EXISTS BookingSeats;
DROP TABLE IF EXISTS Payments;
DROP TABLE IF EXISTS Bookings;
DROP TABLE IF EXISTS Seats;
DROP TABLE IF EXISTS Events;
DROP TABLE IF EXISTS Venues;
DROP TABLE IF EXISTS Users;

-- ============================================================================
-- TABLE: Venues
-- Purpose: Store venue information where events are held
-- ============================================================================
CREATE TABLE Venues (
    venue_id INT AUTO_INCREMENT PRIMARY KEY,
    venue_name VARCHAR(200) NOT NULL,
    city VARCHAR(100) NOT NULL,
    address TEXT,
    capacity INT NOT NULL,
    INDEX idx_city (city)
) ENGINE=InnoDB;

-- ============================================================================
-- TABLE: Events
-- Purpose: Store event details including date, venue, and pricing
-- ============================================================================
CREATE TABLE Events (
    event_id INT AUTO_INCREMENT PRIMARY KEY,
    event_name VARCHAR(200) NOT NULL,
    category VARCHAR(50) NOT NULL, -- e.g., 'Concert', 'Sports', 'Comedy', 'Conference'
    event_date DATE NOT NULL,
    event_time TIME NOT NULL,
    venue_id INT NOT NULL,
    description TEXT,
    image_url VARCHAR(500),
    is_active BOOLEAN DEFAULT TRUE,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,

    -- Foreign key ensures every event must belong to a valid venue
    CONSTRAINT fk_event_venue FOREIGN KEY (venue_id)
        REFERENCES Venues(venue_id)
        ON DELETE CASCADE, -- If venue is deleted, all its events are deleted

    INDEX idx_event_date (event_date),
    INDEX idx_category (category)
) ENGINE=InnoDB;

-- ============================================================================
-- TABLE: Seats
-- Purpose: Store seat inventory for each event with price tiers
-- Note: Each event has its own seat configuration
-- ============================================================================
CREATE TABLE Seats (
    seat_id INT AUTO_INCREMENT PRIMARY KEY,
    event_id INT NOT NULL,
    seat_number VARCHAR(10) NOT NULL, -- e.g., 'A1', 'B15', 'VIP-1'
    seat_category VARCHAR(50) NOT NULL, -- 'General', 'Silver', 'Gold', 'VIP'
    base_price DECIMAL(10,2) NOT NULL, -- Base price before tax

    -- Foreign key ensures seats belong to a valid event
    CONSTRAINT fk_seat_event FOREIGN KEY (event_id)
        REFERENCES Events(event_id)
        ON DELETE CASCADE, -- If event is deleted, all its seats are deleted

    -- Ensure seat numbers are unique per event (same seat number can exist in different events)
    CONSTRAINT unique_seat_per_event UNIQUE (event_id, seat_number),

    INDEX idx_seat_category (seat_category)
) ENGINE=InnoDB;

-- ============================================================================
-- TABLE: Users
-- Purpose: Store user account information
-- ============================================================================
CREATE TABLE Users (
    user_id INT AUTO_INCREMENT PRIMARY KEY,
    full_name VARCHAR(100) NOT NULL,
    email VARCHAR(100) NOT NULL UNIQUE, -- Email must be unique across all users
    phone VARCHAR(15) NOT NULL, -- Customer contact phone number
    password_hash VARCHAR(255) NOT NULL, -- Stored as hashed password
    is_admin BOOLEAN DEFAULT FALSE, -- Admin users have extra privileges
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,

    INDEX idx_email (email)
) ENGINE=InnoDB;

-- ============================================================================
-- TABLE: Bookings
-- Purpose: Store booking header information
-- Note: total_amount is auto-calculated by trigger when BookingSeats are added
-- ============================================================================
CREATE TABLE Bookings (
    booking_id INT AUTO_INCREMENT PRIMARY KEY,
    user_id INT NOT NULL,
    event_id INT NOT NULL,
    booking_date TIMESTAMP DEFAULT CURRENT_TIMESTAMP,

    -- Status can only be one of these three values (enforced by CHECK constraint)
    status ENUM('pending', 'confirmed', 'cancelled') DEFAULT 'pending',

    -- Financial breakdown (monetary amounts in standard currency units)
    base_amount DECIMAL(10,2) DEFAULT 0.00, -- Sum of base prices
    gst_amount DECIMAL(10,2) DEFAULT 0.00, -- Statutory tax (18%)
    total_amount DECIMAL(10,2) DEFAULT 0.00, -- base_amount + gst_amount

    -- Foreign keys
    CONSTRAINT fk_booking_user FOREIGN KEY (user_id)
        REFERENCES Users(user_id)
        ON DELETE CASCADE, -- If user is deleted, their bookings are deleted

    CONSTRAINT fk_booking_event FOREIGN KEY (event_id)
        REFERENCES Events(event_id)
        ON DELETE CASCADE, -- If event is deleted, all bookings are deleted

    -- CHECK constraint: status must be one of the allowed values
    -- Note: ENUM already enforces this, but documenting for clarity
    CONSTRAINT chk_booking_status CHECK (status IN ('pending', 'confirmed', 'cancelled')),

    INDEX idx_user_bookings (user_id),
    INDEX idx_event_bookings (event_id),
    INDEX idx_booking_status (status)
) ENGINE=InnoDB;

-- ============================================================================
-- TABLE: BookingSeats
-- Purpose: Junction table linking bookings to specific seats (many-to-many)
-- Critical constraint: Prevents double booking of the same seat for an event
-- ============================================================================
CREATE TABLE BookingSeats (
    booking_seat_id INT AUTO_INCREMENT PRIMARY KEY,
    booking_id INT NOT NULL,
    event_id INT NOT NULL, -- Denormalized for performance and constraint
    seat_id INT NOT NULL,
    seat_price DECIMAL(10,2) NOT NULL, -- Price at time of booking (may differ from current)

    -- Foreign keys
    CONSTRAINT fk_bs_booking FOREIGN KEY (booking_id)
        REFERENCES Bookings(booking_id)
        ON DELETE CASCADE, -- If booking is deleted, its seats are freed

    CONSTRAINT fk_bs_seat FOREIGN KEY (seat_id)
        REFERENCES Seats(seat_id)
        ON DELETE CASCADE,

    CONSTRAINT fk_bs_event FOREIGN KEY (event_id)
        REFERENCES Events(event_id)
        ON DELETE CASCADE,

    -- CRITICAL CONSTRAINT: Prevents double booking
    -- Same seat cannot be booked twice for the same event
    -- This is the KEY constraint for the viva - prevents race conditions
    CONSTRAINT unique_event_seat UNIQUE (event_id, seat_id),

    INDEX idx_booking_seats (booking_id)
) ENGINE=InnoDB;

-- ============================================================================
-- TABLE: Payments
-- Purpose: Store payment transaction records
-- ============================================================================
CREATE TABLE Payments (
    payment_id INT AUTO_INCREMENT PRIMARY KEY,
    booking_id INT NOT NULL,
    payment_date TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    amount DECIMAL(10,2) NOT NULL, -- Total amount paid in INR
    payment_method VARCHAR(50) DEFAULT 'Online', -- 'Online', 'UPI', 'Card', 'Net Banking'
    transaction_id VARCHAR(100), -- External payment gateway transaction ID
    payment_status ENUM('success', 'failed', 'pending') DEFAULT 'success',

    -- Foreign key
    CONSTRAINT fk_payment_booking FOREIGN KEY (booking_id)
        REFERENCES Bookings(booking_id)
        ON DELETE CASCADE, -- If booking is deleted, payment record is deleted

    INDEX idx_booking_payment (booking_id)
) ENGINE=InnoDB;

-- ============================================================================
-- TRIGGER: update_booking_total
-- Purpose: Automatically recalculate booking totals when seats are added
-- How it works:
--   1. When a new seat is inserted into BookingSeats
--   2. Calculate sum of all seat prices for that booking
--   3. Calculate 18% statutory tax on the base amount
--   4. Update the Bookings table with base_amount, gst_amount, and total_amount
-- Note: Uses DELIMITER to define multi-statement trigger
-- ============================================================================
DELIMITER $$

CREATE TRIGGER update_booking_total
AFTER INSERT ON BookingSeats
FOR EACH ROW
BEGIN
    -- Declare variables to hold calculated amounts
    DECLARE v_base_amount DECIMAL(10,2);
    DECLARE v_gst_amount DECIMAL(10,2);
    DECLARE v_total_amount DECIMAL(10,2);

    -- Step 1: Calculate base amount (sum of all seat prices for this booking)
    SELECT IFNULL(SUM(seat_price), 0.00)
    INTO v_base_amount
    FROM BookingSeats
    WHERE booking_id = NEW.booking_id;

    -- Step 2: Calculate statutory tax at 18%
    SET v_gst_amount = ROUND(v_base_amount * 0.18, 2);

    -- Step 3: Calculate total amount (base + tax)
    SET v_total_amount = v_base_amount + v_gst_amount;

    -- Step 4: Update the Bookings table with all calculated amounts
    UPDATE Bookings
    SET base_amount = v_base_amount,
        gst_amount = v_gst_amount,
        total_amount = v_total_amount
    WHERE booking_id = NEW.booking_id;
END$$

DELIMITER ;

-- ============================================================================
-- VIEW: available_seats_per_event
-- Purpose: Show which seats are still available (not booked) for each event
-- Usage: SELECT * FROM available_seats_per_event WHERE event_id = ?
-- How it works: LEFT JOIN finds seats that don't have a matching booking
-- ============================================================================
CREATE VIEW available_seats_per_event AS
SELECT
    e.event_id,
    e.event_name,
    s.seat_id,
    s.seat_number,
    s.seat_category,
    s.base_price
FROM Events e
INNER JOIN Seats s ON e.event_id = s.event_id
LEFT JOIN BookingSeats bs ON s.seat_id = bs.seat_id
    AND s.event_id = bs.event_id
WHERE bs.booking_seat_id IS NULL -- Seat is available if no booking exists
  AND e.is_active = TRUE
ORDER BY e.event_id, s.seat_category, s.seat_number;

-- ============================================================================
-- VIEW: revenue_per_event
-- Purpose: Calculate total confirmed revenue for each event (for admin dashboard)
-- Usage: SELECT * FROM revenue_per_event ORDER BY total_revenue DESC
-- How it works:
--   - Groups bookings by event
--   - Sums up total_amount for 'confirmed' bookings only
--   - Shows revenue formatted with 2 decimal places
-- ============================================================================
CREATE VIEW revenue_per_event AS
SELECT
    e.event_id,
    e.event_name,
    e.category,
    e.event_date,
    v.venue_name,
    v.city,
    COUNT(DISTINCT b.booking_id) AS total_bookings,
    IFNULL(SUM(b.total_amount), 0.00) AS total_revenue,
    IFNULL(SUM(b.base_amount), 0.00) AS base_revenue,
    IFNULL(SUM(b.gst_amount), 0.00) AS tax_collected
FROM Events e
LEFT JOIN Bookings b ON e.event_id = b.event_id
    AND b.status = 'confirmed' -- Only count confirmed bookings
LEFT JOIN Venues v ON e.venue_id = v.venue_id
GROUP BY e.event_id, e.event_name, e.category, e.event_date, v.venue_name, v.city
ORDER BY total_revenue DESC;
