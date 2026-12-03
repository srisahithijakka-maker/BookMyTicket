-- ============================================================================
-- SEED DATA - Realistic Indian event data
-- ============================================================================

-- ============================================================================
-- VENUES: Real Indian venues with actual cities
-- ============================================================================
INSERT INTO Venues (venue_name, city, address, capacity) VALUES
('Jawaharlal Nehru Stadium', 'Delhi', 'Lodhi Road, Pragati Vihar, New Delhi 110003', 60000),
('DY Patil Stadium', 'Mumbai', 'Sector 7, Nerul, Navi Mumbai, Maharashtra 400706', 55000),
('Phoenix MarketCity', 'Bangalore', 'Whitefield Main Road, Mahadevapura, Bengaluru 560048', 5000);

-- ============================================================================
-- EVENTS: Realistic Indian events across categories
-- ============================================================================
INSERT INTO Events (event_name, category, event_date, event_time, venue_id, description, is_active) VALUES
('Arijit Singh Live - Soulful Night', 'Concert', '2026-11-15', '19:00:00', 1,
 'Experience the magic of Arijit Singh live in concert. A mesmerizing evening of soulful melodies that will leave you spellbound. Featuring hits from Bollywood biggest blockbusters.', TRUE),

('India vs Australia - 3rd T20I', 'Sports', '2026-12-05', '14:00:00', 2,
 'Witness the electrifying clash between India and Australia in the 3rd T20 International. The decider match of the series at the iconic DY Patil Stadium.', TRUE),

('Zakir Khan - Haq Se Single 4.0', 'Comedy', '2026-10-20', '20:00:00', 3,
 'Indias favourite comedian Zakir Khan brings his all-new stand-up special. An evening of laughter, stories, and the legendary Sakht Launda energy.', TRUE),

('TechSpark India 2026', 'Conference', '2026-11-28', '09:00:00', 3,
 'Indias premier tech conference featuring keynotes from industry leaders, hands-on workshops on AI/ML, Cloud Computing, and Blockchain. Networking lunch included.', TRUE),

('AP Dhillon India Tour - First of a Kind', 'Concert', '2026-12-20', '20:00:00', 1,
 'AP Dhillon returns to India for a massive concert experience. Get ready for chart-topping Punjabi hits and an unforgettable night of music and energy.', TRUE);

-- ============================================================================
-- SEATS: ~50 seats across 4 price tiers (General, Silver, Gold, VIP)
-- Pricing reflects realistic Indian event pricing
-- ============================================================================

-- Event 1: Arijit Singh Concert (12 seats)
INSERT INTO Seats (event_id, seat_number, seat_category, base_price) VALUES
(1, 'G-1', 'General', 499.00), (1, 'G-2', 'General', 499.00), (1, 'G-3', 'General', 499.00),
(1, 'S-1', 'Silver', 999.00), (1, 'S-2', 'Silver', 999.00), (1, 'S-3', 'Silver', 999.00),
(1, 'D-1', 'Gold', 1999.00), (1, 'D-2', 'Gold', 1999.00), (1, 'D-3', 'Gold', 1999.00),
(1, 'V-1', 'VIP', 4999.00), (1, 'V-2', 'VIP', 4999.00), (1, 'V-3', 'VIP', 4999.00);

-- Event 2: India vs Australia (12 seats)
INSERT INTO Seats (event_id, seat_number, seat_category, base_price) VALUES
(2, 'G-1', 'General', 799.00), (2, 'G-2', 'General', 799.00), (2, 'G-3', 'General', 799.00),
(2, 'S-1', 'Silver', 1499.00), (2, 'S-2', 'Silver', 1499.00), (2, 'S-3', 'Silver', 1499.00),
(2, 'D-1', 'Gold', 2999.00), (2, 'D-2', 'Gold', 2999.00), (2, 'D-3', 'Gold', 2999.00),
(2, 'V-1', 'VIP', 5999.00), (2, 'V-2', 'VIP', 5999.00), (2, 'V-3', 'VIP', 5999.00);

-- Event 3: Zakir Khan Comedy (8 seats - smaller venue)
INSERT INTO Seats (event_id, seat_number, seat_category, base_price) VALUES
(3, 'G-1', 'General', 499.00), (3, 'G-2', 'General', 499.00),
(3, 'S-1', 'Silver', 999.00), (3, 'S-2', 'Silver', 999.00),
(3, 'D-1', 'Gold', 1499.00), (3, 'D-2', 'Gold', 1499.00),
(3, 'V-1', 'VIP', 2999.00), (3, 'V-2', 'VIP', 2999.00);

-- Event 4: TechSpark Conference (8 seats)
INSERT INTO Seats (event_id, seat_number, seat_category, base_price) VALUES
(4, 'G-1', 'General', 999.00), (4, 'G-2', 'General', 999.00),
(4, 'S-1', 'Silver', 1999.00), (4, 'S-2', 'Silver', 1999.00),
(4, 'D-1', 'Gold', 3499.00), (4, 'D-2', 'Gold', 3499.00),
(4, 'V-1', 'VIP', 4999.00), (4, 'V-2', 'VIP', 4999.00);

-- Event 5: AP Dhillon Concert (10 seats)
INSERT INTO Seats (event_id, seat_number, seat_category, base_price) VALUES
(5, 'G-1', 'General', 699.00), (5, 'G-2', 'General', 699.00), (5, 'G-3', 'General', 699.00),
(5, 'S-1', 'Silver', 1299.00), (5, 'S-2', 'Silver', 1299.00),
(5, 'D-1', 'Gold', 2499.00), (5, 'D-2', 'Gold', 2499.00),
(5, 'V-1', 'VIP', 4499.00), (5, 'V-2', 'VIP', 4499.00), (5, 'V-3', 'VIP', 4499.00);

-- ============================================================================
-- USERS: 10 realistic Indian users (passwords are hashed 'password123')
-- Phone numbers are valid 10-digit Indian numbers starting with 6-9
-- ============================================================================
INSERT INTO Users (full_name, email, phone, password_hash, is_admin) VALUES
('Aarav Sharma', 'aarav.sharma@gmail.com', '9876543210', '$2a$10$dummy_hash_aarav_placeholder_for_password123', FALSE),
('Diya Patel', 'diya.patel@outlook.com', '8765432109', '$2a$10$dummy_hash_diya_placeholder_for_password123', FALSE),
('Vihaan Reddy', 'vihaan.reddy@yahoo.com', '7654321098', '$2a$10$dummy_hash_vihaan_placeholder_for_password123', FALSE),
('Ananya Iyer', 'ananya.iyer@gmail.com', '9988776655', '$2a$10$dummy_hash_ananya_placeholder_for_password123', FALSE),
('Rohan Gupta', 'rohan.gupta@hotmail.com', '8877665544', '$2a$10$dummy_hash_rohan_placeholder_for_password123', FALSE),
('Priya Nair', 'priya.nair@gmail.com', '7766554433', '$2a$10$dummy_hash_priya_placeholder_for_password123', FALSE),
('Arjun Mehta', 'arjun.mehta@gmail.com', '6655443322', '$2a$10$dummy_hash_arjun_placeholder_for_password123', FALSE),
('Kavya Joshi', 'kavya.joshi@outlook.com', '9123456789', '$2a$10$dummy_hash_kavya_placeholder_for_password123', FALSE),
('Ishaan Verma', 'ishaan.verma@gmail.com', '8234567890', '$2a$10$dummy_hash_ishaan_placeholder_for_password123', FALSE),
('Admin User', 'admin@ticketbooking.in', '9000000001', '$2a$10$dummy_hash_admin_placeholder_for_password123', TRUE);

-- ============================================================================
-- SAMPLE BOOKINGS: Mix of confirmed, cancelled, and pending bookings
-- Note: total amounts will be auto-calculated by trigger when BookingSeats inserted
-- ============================================================================

-- Booking 1: Aarav books 2 Gold seats for Arijit Singh (confirmed)
INSERT INTO Bookings (user_id, event_id, status) VALUES (1, 1, 'confirmed');
INSERT INTO BookingSeats (booking_id, event_id, seat_id, seat_price) VALUES
(1, 1, 7, 1999.00), -- D-1 Gold
(1, 1, 8, 1999.00); -- D-2 Gold

-- Booking 2: Diya books 1 VIP seat for India vs Aus (confirmed)
INSERT INTO Bookings (user_id, event_id, status) VALUES (2, 2, 'confirmed');
INSERT INTO BookingSeats (booking_id, event_id, seat_id, seat_price) VALUES
(2, 2, 24, 5999.00); -- V-3 VIP

-- Booking 3: Vihaan books 2 Silver seats for Zakir Khan (cancelled)
INSERT INTO Bookings (user_id, event_id, status) VALUES (3, 3, 'cancelled');
INSERT INTO BookingSeats (booking_id, event_id, seat_id, seat_price) VALUES
(3, 3, 27, 999.00),  -- S-1 Silver
(3, 3, 28, 999.00);  -- S-2 Silver

-- Booking 4: Ananya books 1 General seat for TechSpark (pending)
INSERT INTO Bookings (user_id, event_id, status) VALUES (4, 4, 'pending');
INSERT INTO BookingSeats (booking_id, event_id, seat_id, seat_price) VALUES
(4, 4, 33, 999.00); -- G-1 General

-- Booking 5: Rohan books 2 VIP seats for AP Dhillon (confirmed)
INSERT INTO Bookings (user_id, event_id, status) VALUES (5, 5, 'confirmed');
INSERT INTO BookingSeats (booking_id, event_id, seat_id, seat_price) VALUES
(5, 5, 48, 4499.00), -- V-2 VIP
(5, 5, 49, 4499.00); -- V-3 VIP

-- Insert payments for confirmed bookings
INSERT INTO Payments (booking_id, amount, payment_method, transaction_id, payment_status) VALUES
(1, 4717.64, 'UPI', 'TXN20261115001', 'success'),   -- 3998 + 18% GST
(2, 7078.82, 'Card', 'TXN20261205001', 'success'),   -- 5999 + 18% GST
(5, 10617.64, 'Net Banking', 'TXN20261220001', 'success'); -- 8998 + 18% GST
