package com.ticketbooking.dao;

import com.ticketbooking.model.Event;
import com.ticketbooking.model.Venue;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Repository;

import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.Statement;
import java.sql.Time;
import java.util.List;
import java.util.Optional;

/**
 * Data Access Object for Events and Venues tables.
 * Contains raw SQL with JOINs for fetching events with venue info.
 */
@Repository
public class EventDao {

    private final JdbcTemplate jdbcTemplate;

    public EventDao(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    /**
     * RowMapper for Event with Venue JOIN data.
     * Maps joined columns (venue_name, city) from Venues table.
     */
    private final RowMapper<Event> eventWithVenueMapper = (rs, rowNum) -> {
        Event event = new Event();
        event.setEventId(rs.getInt("event_id"));
        event.setEventName(rs.getString("event_name"));
        event.setCategory(rs.getString("category"));
        event.setEventDate(rs.getDate("event_date").toLocalDate());
        event.setEventTime(rs.getTime("event_time").toLocalTime());
        event.setVenueId(rs.getInt("venue_id"));
        event.setDescription(rs.getString("description"));
        event.setActive(rs.getBoolean("is_active"));
        event.setVenueName(rs.getString("venue_name"));
        event.setCity(rs.getString("city"));
        return event;
    };

    private final RowMapper<Venue> venueRowMapper = (rs, rowNum) -> {
        Venue venue = new Venue();
        venue.setVenueId(rs.getInt("venue_id"));
        venue.setVenueName(rs.getString("venue_name"));
        venue.setCity(rs.getString("city"));
        venue.setAddress(rs.getString("address"));
        venue.setCapacity(rs.getInt("capacity"));
        return venue;
    };

    /**
     * Get all active events with venue info and starting price.
     * SQL: Uses INNER JOIN to combine Events and Venues tables,
     *      and a subquery to find the minimum seat price per event.
     */
    public List<Event> findAllActiveEvents() {
        String sql = """
            SELECT e.*, v.venue_name, v.city,
                   (SELECT MIN(s.base_price) FROM Seats s WHERE s.event_id = e.event_id) AS starting_price,
                   (SELECT COUNT(*) FROM available_seats_per_event a WHERE a.event_id = e.event_id) AS available_seats
            FROM Events e
            INNER JOIN Venues v ON e.venue_id = v.venue_id
            WHERE e.is_active = TRUE
            ORDER BY e.event_date ASC
        """;

        return jdbcTemplate.query(sql, (rs, rowNum) -> {
            Event event = eventWithVenueMapper.mapRow(rs, rowNum);
            event.setStartingPrice(rs.getBigDecimal("starting_price"));
            event.setAvailableSeats(rs.getInt("available_seats"));
            return event;
        });
    }

    /**
     * Find a single event by ID with venue details.
     */
    public Optional<Event> findById(int eventId) {
        String sql = """
            SELECT e.*, v.venue_name, v.city,
                   (SELECT MIN(s.base_price) FROM Seats s WHERE s.event_id = e.event_id) AS starting_price,
                   (SELECT COUNT(*) FROM available_seats_per_event a WHERE a.event_id = e.event_id) AS available_seats
            FROM Events e
            INNER JOIN Venues v ON e.venue_id = v.venue_id
            WHERE e.event_id = ?
        """;

        List<Event> events = jdbcTemplate.query(sql, (rs, rowNum) -> {
            Event event = eventWithVenueMapper.mapRow(rs, rowNum);
            event.setStartingPrice(rs.getBigDecimal("starting_price"));
            event.setAvailableSeats(rs.getInt("available_seats"));
            return event;
        }, eventId);

        return events.isEmpty() ? Optional.empty() : Optional.of(events.get(0));
    }

    /**
     * Insert a new event (admin feature).
     */
    public int save(Event event) {
        String sql = "INSERT INTO Events (event_name, category, event_date, event_time, venue_id, description, is_active) "
                   + "VALUES (?, ?, ?, ?, ?, ?, ?)";

        KeyHolder keyHolder = new GeneratedKeyHolder();
        jdbcTemplate.update(connection -> {
            PreparedStatement ps = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS);
            ps.setString(1, event.getEventName());
            ps.setString(2, event.getCategory());
            ps.setDate(3, Date.valueOf(event.getEventDate()));
            ps.setTime(4, Time.valueOf(event.getEventTime()));
            ps.setInt(5, event.getVenueId());
            ps.setString(6, event.getDescription());
            ps.setBoolean(7, event.isActive());
            return ps;
        }, keyHolder);

        return keyHolder.getKey().intValue();
    }

    /**
     * Get all venues (for event creation dropdown).
     */
    public List<Venue> findAllVenues() {
        String sql = "SELECT * FROM Venues ORDER BY venue_name";
        return jdbcTemplate.query(sql, venueRowMapper);
    }

    /**
     * Get all events (admin view, including inactive).
     */
    public List<Event> findAllEvents() {
        String sql = """
            SELECT e.*, v.venue_name, v.city,
                   (SELECT MIN(s.base_price) FROM Seats s WHERE s.event_id = e.event_id) AS starting_price,
                   (SELECT COUNT(*) FROM available_seats_per_event a WHERE a.event_id = e.event_id) AS available_seats
            FROM Events e
            INNER JOIN Venues v ON e.venue_id = v.venue_id
            ORDER BY e.event_date ASC
        """;

        return jdbcTemplate.query(sql, (rs, rowNum) -> {
            Event event = eventWithVenueMapper.mapRow(rs, rowNum);
            event.setStartingPrice(rs.getBigDecimal("starting_price"));
            event.setAvailableSeats(rs.getInt("available_seats"));
            return event;
        });
    }
}
