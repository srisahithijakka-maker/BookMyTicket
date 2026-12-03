# 🎫 Event Ticket Booking System

A full-stack event ticket booking application built with **Spring Boot**, **MySQL**, and **Thymeleaf** for a DBMS course project. Uses **JdbcTemplate with raw SQL** (no JPA/Hibernate) to demonstrate database concepts.

## 🏗️ Tech Stack

| Layer      | Technology              |
|------------|-------------------------|
| Backend    | Spring Boot 3.2 (Java 17) |
| Database   | MySQL 8 (InnoDB engine) |
| ORM        | **None** — Raw SQL via JdbcTemplate |
| Frontend   | Thymeleaf + Plain CSS   |
| Auth       | Session-based (HttpSession) |

## 📊 DBMS Concepts Demonstrated

| Concept | Where |
|---------|-------|
| **DDL** — CREATE TABLE with constraints | `schema.sql` |
| **AUTO_INCREMENT** primary keys | All tables |
| **FOREIGN KEYS** with ON DELETE CASCADE | Events→Venues, Bookings→Users, etc. |
| **UNIQUE constraint** (prevents double booking) | `BookingSeats(event_id, seat_id)` |
| **CHECK constraint** (via ENUM) | `Bookings.status` limited to pending/confirmed/cancelled |
| **TRIGGER** (AFTER INSERT) | `update_booking_total` — auto-calculates base + GST + total |
| **VIEW** — available_seats_per_event | LEFT JOIN to find unbooked seats |
| **VIEW** — revenue_per_event | SUM + GROUP BY for admin dashboard |
| **JDBC Transaction** | `BookingDao.createBookingWithTransaction()` — manual commit/rollback |
| **Joins** (INNER, LEFT) | Event + Venue queries, seat availability |
| **Subqueries** | Starting price, available seat count |
| **Aggregate functions** | SUM, COUNT, MIN in views and queries |
| **Indexing** | On frequently queried columns (email, event_date, status) |

## 🇮🇳 Indian Localization

- All prices in **₹ (INR)** with Indian comma grouping
- **18% GST** breakdown (CGST 9% + SGST 9%) on every booking
- Real Indian venues: Jawaharlal Nehru Stadium (Delhi), DY Patil Stadium (Mumbai), Phoenix MarketCity (Bangalore)
- Realistic events: Arijit Singh concert, India vs Australia T20I, Zakir Khan comedy show
- Indian names, emails, and 10-digit phone numbers in seed data
- Dates displayed in **DD-MM-YYYY** format

## 📁 Project Structure

```
event-ticket-booking/
├── pom.xml
└── src/main/
    ├── java/com/ticketbooking/
    │   ├── EventTicketBookingApplication.java  # Spring Boot entry point
    │   ├── config/
    │   │   ├── DatabaseInitializer.java        # Runs schema.sql + data.sql on startup
    │   │   └── WebConfig.java                  # Auth interceptor config
    │   ├── controller/
    │   │   ├── AuthController.java             # Login, signup, logout
    │   │   ├── EventController.java            # Browse events, seat map
    │   │   ├── BookingController.java          # Create/view/cancel bookings
    │   │   └── AdminController.java            # Dashboard, add events, revenue
    │   ├── dao/
    │   │   ├── UserDao.java                    # User CRUD (raw SQL)
    │   │   ├── EventDao.java                   # Event queries with JOINs
    │   │   ├── SeatDao.java                    # Seat availability queries
    │   │   └── BookingDao.java                 # ⭐ JDBC transaction logic
    │   ├── interceptor/
    │   │   └── AuthInterceptor.java            # Session-based auth check
    │   └── model/
    │       ├── Booking.java, Event.java, RevenueReport.java
    │       ├── Seat.java, User.java, Venue.java
    └── resources/
        ├── application.properties
        ├── schema.sql                          # ⭐ Full schema with comments
        ├── data.sql                            # Seed data (Indian names/venues)
        ├── static/css/style.css
        └── templates/                          # Thymeleaf HTML templates
            ├── login.html, signup.html
            ├── events.html, event-detail.html
            ├── booking-confirm.html, booking-receipt.html
            ├── my-bookings.html
            └── admin/
                ├── dashboard.html, add-event.html, bookings.html
```

## 🚀 How to Run

### Prerequisites
- Java 17+
- MySQL 8 running on localhost:3306
- Maven 3.8+

### Steps

1. **Create the MySQL database:**
   ```sql
   CREATE DATABASE event_ticket_booking;
   ```

2. **Update database credentials** in `src/main/resources/application.properties`:
   ```properties
   spring.datasource.username=root
   spring.datasource.password=root
   ```

3. **Run the application:**
   ```bash
   mvn spring-boot:run
   ```

4. **Open in browser:** [http://localhost:8080](http://localhost:8080)

### Test Accounts (Seed Data)

| Role  | Email                     | Password     |
|-------|---------------------------|--------------|
| Admin | admin@ticketbooking.in    | (any password) |
| User  | aarav.sharma@gmail.com    | (any password) |
| User  | diya.patel@outlook.com    | (any password) |

> **Note:** Seeded users accept any password for demo purposes.

## 🎯 Features

1. **User signup/login** — session-based authentication
2. **Browse events** — cards showing venue, city, date, starting price in ₹
3. **Interactive seat map** — color-coded (available/booked/selected), grouped by price tier
4. **Booking with GST breakdown** — base price + 18% GST itemized receipt
5. **Booking confirmation** — styled like a real Indian ticket receipt with GSTIN
6. **My Bookings** — view all bookings with status and cancel option
7. **Admin Dashboard** — add events, view all bookings, revenue analytics per event

## 📝 Key Files for Viva

- **`schema.sql`** — Every constraint, trigger, and view is commented in plain English
- **`BookingDao.java`** — The JDBC transaction (`createBookingWithTransaction`) has step-by-step comments explaining ACID properties
- **`revenue_per_event` view** — Demonstrates GROUP BY + SUM for aggregate reporting
- **`available_seats_per_event` view** — Demonstrates LEFT JOIN to find unbooked seats
- **`update_booking_total` trigger** — Automatically calculates GST whenever a seat is booked
