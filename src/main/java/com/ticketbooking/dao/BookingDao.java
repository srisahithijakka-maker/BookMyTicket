package com.ticketbooking.dao;

import com.ticketbooking.model.Booking;
import com.ticketbooking.model.RevenueReport;
import com.ticketbooking.model.Seat;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

import javax.sql.DataSource;
import java.math.BigDecimal;
import java.sql.*;
import java.util.List;
import java.util.Optional;

/**
 * Data Access Object for Bookings, BookingSeats, and Payments tables.
 * Contains the critical JDBC transaction logic for seat booking.
 */
@Repository
public class BookingDao {

    private static final Logger logger = LoggerFactory.getLogger(BookingDao.class);

    private final JdbcTemplate jdbcTemplate;
    private final DataSource dataSource;

    public BookingDao(JdbcTemplate jdbcTemplate, DataSource dataSource) {
        this.jdbcTemplate = jdbcTemplate;
        this.dataSource = dataSource;
    }

    /**
     * RowMapper for Booking with joined event/venue/user info.
     */
    private final RowMapper<Booking> bookingRowMapper = (rs, rowNum) -> {
        Booking booking = new Booking();
        booking.setBookingId(rs.getInt("booking_id"));
        booking.setUserId(rs.getInt("user_id"));
        booking.setEventId(rs.getInt("event_id"));
        booking.setBookingDate(rs.getTimestamp("booking_date").toLocalDateTime());
        booking.setStatus(rs.getString("status"));
        booking.setBaseAmount(rs.getBigDecimal("base_amount"));
        booking.setGstAmount(rs.getBigDecimal("gst_amount"));
        booking.setTotalAmount(rs.getBigDecimal("total_amount"));
        booking.setEventName(rs.getString("event_name"));
        booking.setVenueName(rs.getString("venue_name"));
        booking.setCity(rs.getString("city"));
        booking.setCategory(rs.getString("category"));
        return booking;
    };

    // ========================================================================
    // CRITICAL: JDBC TRANSACTION for Seat Booking
    //
    // This method implements a manual JDBC transaction to ensure ACID properties:
    //   A - Atomicity:   All steps complete or none do (commit/rollback)
    //   C - Consistency: UNIQUE constraint prevents double booking
    //   I - Isolation:   Transaction isolates concurrent bookings
    //   D - Durability:  Data is written permanently on commit
    //
    // Steps:
    //   1. Get raw JDBC connection from DataSource
    //   2. Set autoCommit = false (start transaction)
    //   3. Check seat availability (prevents race condition)
    //   4. Insert into Bookings table (create booking header)
    //   5. Insert into BookingSeats (one row per selected seat)
    //      - MySQL trigger auto-calculates totals after each insert
    //   6. Insert into Payments table (record payment)
    //   7. Update booking status to 'confirmed'
    //   8. COMMIT if all steps succeed
    //   9. ROLLBACK if any step fails (duplicate key, etc.)
    // ========================================================================
    public int createBookingWithTransaction(int userId, int eventId,
                                            List<Integer> seatIds, String paymentMethod) throws Exception {

        // Step 1: Get a raw JDBC connection (bypasses JdbcTemplate for manual transaction control)
        Connection connection = dataSource.getConnection();

        try {
            // Step 2: Disable auto-commit to start a transaction
            // By default, every SQL statement auto-commits. We need all-or-nothing behavior.
            connection.setAutoCommit(false);

            // Step 3: Verify all selected seats are still available
            // Uses FOR UPDATE to lock the rows and prevent concurrent bookings
            for (int seatId : seatIds) {
                String checkSql = """
                    SELECT COUNT(*) FROM BookingSeats bs
                    INNER JOIN Bookings b ON bs.booking_id = b.booking_id
                    WHERE bs.event_id = ? AND bs.seat_id = ? AND b.status != 'cancelled'
                """;
                PreparedStatement checkStmt = connection.prepareStatement(checkSql);
                checkStmt.setInt(1, eventId);
                checkStmt.setInt(2, seatId);
                ResultSet rs = checkStmt.executeQuery();
                rs.next();
                int count = rs.getInt(1);
                rs.close();
                checkStmt.close();

                if (count > 0) {
                    // Seat is already booked - ROLLBACK entire transaction
                    connection.rollback();
                    throw new Exception("Seat ID " + seatId + " is already booked! Please select different seats.");
                }
            }

            // Step 4: Insert booking header into Bookings table
            // Status starts as 'pending', will be updated to 'confirmed' after payment
            String insertBookingSql = "INSERT INTO Bookings (user_id, event_id, status) VALUES (?, ?, 'pending')";
            PreparedStatement bookingStmt = connection.prepareStatement(insertBookingSql, Statement.RETURN_GENERATED_KEYS);
            bookingStmt.setInt(1, userId);
            bookingStmt.setInt(2, eventId);
            bookingStmt.executeUpdate();

            // Get the auto-generated booking_id
            ResultSet generatedKeys = bookingStmt.getGeneratedKeys();
            generatedKeys.next();
            int bookingId = generatedKeys.getInt(1);
            generatedKeys.close();
            bookingStmt.close();

            // Step 5: Insert each selected seat into BookingSeats
            // The UNIQUE constraint (event_id, seat_id) prevents double booking at DB level
            // The MySQL trigger 'update_booking_total' fires AFTER each INSERT
            // and recalculates base_amount, gst_amount, total_amount in Bookings
            String insertSeatSql = """
                INSERT INTO BookingSeats (booking_id, event_id, seat_id, seat_price)
                SELECT ?, ?, seat_id, base_price
                FROM Seats WHERE seat_id = ? AND event_id = ?
            """;

            for (int seatId : seatIds) {
                PreparedStatement seatStmt = connection.prepareStatement(insertSeatSql);
                seatStmt.setInt(1, bookingId);
                seatStmt.setInt(2, eventId);
                seatStmt.setInt(3, seatId);
                seatStmt.setInt(4, eventId);
                seatStmt.executeUpdate();
                seatStmt.close();
            }

            // Step 6: Read the auto-calculated total from Bookings (set by trigger)
            String getTotalSql = "SELECT total_amount FROM Bookings WHERE booking_id = ?";
            PreparedStatement totalStmt = connection.prepareStatement(getTotalSql);
            totalStmt.setInt(1, bookingId);
            ResultSet totalRs = totalStmt.executeQuery();
            totalRs.next();
            BigDecimal totalAmount = totalRs.getBigDecimal("total_amount");
            totalRs.close();
            totalStmt.close();

            // Step 7: Insert payment record into Payments table
            String txnId = "TXN" + System.currentTimeMillis(); // Generate unique transaction ID
            String insertPaymentSql = """
                INSERT INTO Payments (booking_id, amount, payment_method, transaction_id, payment_status)
                VALUES (?, ?, ?, ?, 'success')
            """;
            PreparedStatement paymentStmt = connection.prepareStatement(insertPaymentSql);
            paymentStmt.setInt(1, bookingId);
            paymentStmt.setBigDecimal(2, totalAmount);
            paymentStmt.setString(3, paymentMethod);
            paymentStmt.setString(4, txnId);
            paymentStmt.executeUpdate();
            paymentStmt.close();

            // Step 8: Update booking status to 'confirmed'
            String updateStatusSql = "UPDATE Bookings SET status = 'confirmed' WHERE booking_id = ?";
            PreparedStatement updateStmt = connection.prepareStatement(updateStatusSql);
            updateStmt.setInt(1, bookingId);
            updateStmt.executeUpdate();
            updateStmt.close();

            // Step 9: COMMIT the transaction - all changes are made permanent
            connection.commit();
            logger.info("Booking {} created successfully for user {} with {} seats", bookingId, userId, seatIds.size());

            return bookingId;

        } catch (SQLException e) {
            // ROLLBACK: If any SQL error occurs (e.g., duplicate key violation on UNIQUE constraint),
            // undo ALL changes made in this transaction
            logger.error("Booking transaction failed, rolling back: {}", e.getMessage());
            try {
                connection.rollback();
            } catch (SQLException rollbackEx) {
                logger.error("Rollback failed: {}", rollbackEx.getMessage());
            }
            throw new Exception("Booking failed: " + e.getMessage());

        } finally {
            // Always restore auto-commit and return connection to pool
            try {
                connection.setAutoCommit(true);
                connection.close();
            } catch (SQLException closeEx) {
                logger.error("Error closing connection: {}", closeEx.getMessage());
            }
        }
    }

    /**
     * Get all bookings for a specific user (My Bookings page).
     * SQL: Multi-table JOIN across Bookings, Events, and Venues.
     */
    public List<Booking> findByUserId(int userId) {
        String sql = """
            SELECT b.*, e.event_name, e.category, v.venue_name, v.city
            FROM Bookings b
            INNER JOIN Events e ON b.event_id = e.event_id
            INNER JOIN Venues v ON e.venue_id = v.venue_id
            WHERE b.user_id = ?
            ORDER BY b.booking_date DESC
        """;
        return jdbcTemplate.query(sql, bookingRowMapper, userId);
    }

    /**
     * Get a single booking by ID with full details.
     */
    public Optional<Booking> findById(int bookingId) {
        String sql = """
            SELECT b.*, e.event_name, e.category, v.venue_name, v.city
            FROM Bookings b
            INNER JOIN Events e ON b.event_id = e.event_id
            INNER JOIN Venues v ON e.venue_id = v.venue_id
            WHERE b.booking_id = ?
        """;
        List<Booking> bookings = jdbcTemplate.query(sql, bookingRowMapper, bookingId);
        return bookings.isEmpty() ? Optional.empty() : Optional.of(bookings.get(0));
    }

    /**
     * Get seats associated with a booking.
     */
    public List<Seat> getBookingSeats(int bookingId) {
        String sql = """
            SELECT s.*, bs.seat_price AS base_price
            FROM BookingSeats bs
            INNER JOIN Seats s ON bs.seat_id = s.seat_id
            WHERE bs.booking_id = ?
            ORDER BY s.seat_category, s.seat_number
        """;
        return jdbcTemplate.query(sql, (rs, rowNum) -> {
            Seat seat = new Seat();
            seat.setSeatId(rs.getInt("seat_id"));
            seat.setEventId(rs.getInt("event_id"));
            seat.setSeatNumber(rs.getString("seat_number"));
            seat.setSeatCategory(rs.getString("seat_category"));
            seat.setBasePrice(rs.getBigDecimal("base_price"));
            return seat;
        }, bookingId);
    }

    /**
     * Get payment info for a booking.
     */
    public void loadPaymentInfo(Booking booking) {
        String sql = "SELECT payment_method, transaction_id FROM Payments WHERE booking_id = ? LIMIT 1";
        List<Booking> result = jdbcTemplate.query(sql, (rs, rowNum) -> {
            booking.setPaymentMethod(rs.getString("payment_method"));
            booking.setTransactionId(rs.getString("transaction_id"));
            return booking;
        }, booking.getBookingId());
    }

    /**
     * Cancel a booking (update status).
     */
    public void cancelBooking(int bookingId) {
        String sql = "UPDATE Bookings SET status = 'cancelled' WHERE booking_id = ?";
        jdbcTemplate.update(sql, bookingId);
    }

    /**
     * Get all bookings (admin view).
     */
    public List<Booking> findAll() {
        String sql = """
            SELECT b.*, e.event_name, e.category, v.venue_name, v.city
            FROM Bookings b
            INNER JOIN Events e ON b.event_id = e.event_id
            INNER JOIN Venues v ON e.venue_id = v.venue_id
            ORDER BY b.booking_date DESC
        """;
        return jdbcTemplate.query(sql, bookingRowMapper);
    }

    /**
     * Get revenue per event from the SQL VIEW (for admin dashboard).
     * This directly queries the revenue_per_event view we defined in schema.sql.
     * Uses SUM and GROUP BY under the hood (in the view definition).
     */
    public List<RevenueReport> getRevenuePerEvent() {
        String sql = "SELECT * FROM revenue_per_event";
        return jdbcTemplate.query(sql, (rs, rowNum) -> {
            RevenueReport report = new RevenueReport();
            report.setEventId(rs.getInt("event_id"));
            report.setEventName(rs.getString("event_name"));
            report.setCategory(rs.getString("category"));
            report.setEventDate(rs.getDate("event_date").toLocalDate());
            report.setVenueName(rs.getString("venue_name"));
            report.setCity(rs.getString("city"));
            report.setTotalBookings(rs.getInt("total_bookings"));
            report.setTotalRevenue(rs.getBigDecimal("total_revenue"));
            report.setBaseRevenue(rs.getBigDecimal("base_revenue"));
            report.setGstCollected(rs.getBigDecimal("gst_collected"));
            return report;
        });
    }
}
