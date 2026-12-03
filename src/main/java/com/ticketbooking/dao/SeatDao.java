package com.ticketbooking.dao;

import com.ticketbooking.model.Seat;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * Data Access Object for Seats table.
 * Used to fetch available/booked seats for the seat map and booking.
 */
@Repository
public class SeatDao {

    private final JdbcTemplate jdbcTemplate;

    public SeatDao(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    /**
     * RowMapper for Seat with booked status.
     */
    private final RowMapper<Seat> seatRowMapper = (rs, rowNum) -> {
        Seat seat = new Seat();
        seat.setSeatId(rs.getInt("seat_id"));
        seat.setEventId(rs.getInt("event_id"));
        seat.setSeatNumber(rs.getString("seat_number"));
        seat.setSeatCategory(rs.getString("seat_category"));
        seat.setBasePrice(rs.getBigDecimal("base_price"));
        return seat;
    };

    /**
     * Get all seats for an event with their booking status.
     * SQL: LEFT JOIN with BookingSeats to determine which seats are booked.
     * A seat is booked if there's a matching row in BookingSeats (booking_seat_id IS NOT NULL).
     * We also exclude seats from cancelled bookings so they can be re-booked.
     */
    public List<Seat> findSeatsByEventId(int eventId) {
        String sql = """
            SELECT s.*,
                   CASE WHEN bs.booking_seat_id IS NOT NULL THEN TRUE ELSE FALSE END AS is_booked
            FROM Seats s
            LEFT JOIN BookingSeats bs ON s.seat_id = bs.seat_id AND s.event_id = bs.event_id
                AND bs.booking_id IN (SELECT b.booking_id FROM Bookings b WHERE b.status != 'cancelled')
            WHERE s.event_id = ?
            ORDER BY FIELD(s.seat_category, 'VIP', 'Gold', 'Silver', 'General'), s.seat_number
        """;

        return jdbcTemplate.query(sql, (rs, rowNum) -> {
            Seat seat = seatRowMapper.mapRow(rs, rowNum);
            seat.setBooked(rs.getBoolean("is_booked"));
            return seat;
        }, eventId);
    }

    /**
     * Find a specific seat by ID.
     */
    public Seat findById(int seatId) {
        String sql = "SELECT * FROM Seats WHERE seat_id = ?";
        List<Seat> seats = jdbcTemplate.query(sql, seatRowMapper, seatId);
        return seats.isEmpty() ? null : seats.get(0);
    }

    /**
     * Check if a seat is currently available (not booked by non-cancelled booking).
     * Returns true if available, false if already booked.
     */
    public boolean isSeatAvailable(int eventId, int seatId) {
        String sql = """
            SELECT COUNT(*) FROM BookingSeats bs
            INNER JOIN Bookings b ON bs.booking_id = b.booking_id
            WHERE bs.event_id = ? AND bs.seat_id = ? AND b.status != 'cancelled'
        """;
        Integer count = jdbcTemplate.queryForObject(sql, Integer.class, eventId, seatId);
        return count == null || count == 0;
    }

    /**
     * Add seats for a new event (admin feature).
     */
    public void saveSeat(Seat seat) {
        String sql = "INSERT INTO Seats (event_id, seat_number, seat_category, base_price) VALUES (?, ?, ?, ?)";
        jdbcTemplate.update(sql, seat.getEventId(), seat.getSeatNumber(),
                          seat.getSeatCategory(), seat.getBasePrice());
    }
}
