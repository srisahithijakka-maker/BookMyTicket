# BookMyTicket – Event Ticket Booking System

BookMyTicket is a web-based event ticket booking application built using Java, Spring Boot, MySQL, and Thymeleaf. It allows users to browse events, select seats, make bookings, and view their booking details.

## Tech Stack

- **Backend:** Java, Spring Boot
- **Frontend:** HTML, CSS, JavaScript, Thymeleaf
- **Database:** MySQL
- **Database Connectivity:** JDBC / JdbcTemplate
- **Build Tool:** Maven

## Features

- User registration and login
- Browse available events
- View event details and venue information
- Interactive seat selection
- Book tickets based on seat availability
- Automatic calculation of ticket amount and GST
- Booking confirmation and receipt generation
- View booking history
- Cancel bookings
- Admin dashboard for managing events and viewing bookings

## Project Structure

```text
BookMyTicket/
├── pom.xml
├── mvnw
├── mvnw.cmd
└── src/
    └── main/
        ├── java/com/ticketbooking/
        │   ├── config/
        │   ├── controller/
        │   ├── dao/
        │   ├── interceptor/
        │   ├── model/
        │   └── EventTicketBookingApplication.java
        └── resources/
            ├── application.properties
            ├── schema.sql
            ├── data.sql
            ├── static/
            │   └── css/
            └── templates/
```

## Prerequisites

- Java 17 or above
- MySQL
- Apache Maven
- IDE such as VS Code or IntelliJ IDEA

## Setup and Installation

1. Clone the repository:

   ```bash
   git clone https://github.com/srisahithijakka-maker/BookMyTicket.git
   ```

2. Navigate to the project directory:

   ```bash
   cd BookMyTicket
   ```

3. Create the MySQL database:

   ```sql
   CREATE DATABASE event_ticket_booking;
   ```

4. Configure the database connection in `src/main/resources/application.properties`.

   Set your MySQL username and configure the password using the `DB_PASSWORD` environment variable:

   ```properties
   spring.datasource.username=root
   spring.datasource.password=${DB_PASSWORD}
   ```

5. Set the database password and run the application.

   **Windows PowerShell:**

   ```powershell
   $env:DB_PASSWORD="your_mysql_password"
   mvn spring-boot:run
   ```

   ** macOS / Linux:**

   ```bash
   export DB_PASSWORD="your_mysql_password"
   mvn spring-boot:run
   ```

6. Open the application in your browser:

   ```text
   http://localhost:8080
   ```

## Booking Process

1. Register or log in to your account.
2. Browse the available events.
3. Select an event and view its details.
4. Choose your preferred seats.
5. Confirm the booking.
6. View the booking confirmation and receipt.
7. Access your bookings from the My Bookings section.

## Future Enhancements

- Integration with a real payment gateway
- Email notifications for booking confirmations
- Improved event search and filtering
- Enhanced booking and user management

---

**BookMyTicket** – Making event ticket booking simple and convenient.
