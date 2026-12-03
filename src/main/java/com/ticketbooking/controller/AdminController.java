package com.ticketbooking.controller;

import com.ticketbooking.dao.BookingDao;
import com.ticketbooking.dao.EventDao;
import com.ticketbooking.dao.SeatDao;
import com.ticketbooking.model.*;
import jakarta.servlet.http.HttpSession;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

/**
 * Admin controller for managing events, viewing all bookings, and revenue reports.
 */
@Controller
@RequestMapping("/admin")
public class AdminController {

    private final EventDao eventDao;
    private final BookingDao bookingDao;
    private final SeatDao seatDao;

    public AdminController(EventDao eventDao, BookingDao bookingDao, SeatDao seatDao) {
        this.eventDao = eventDao;
        this.bookingDao = bookingDao;
        this.seatDao = seatDao;
    }

    /**
     * Admin dashboard - shows revenue per event using the SQL VIEW.
     */
    @GetMapping("/dashboard")
    public String dashboard(Model model, HttpSession session) {
        List<RevenueReport> revenueReports = bookingDao.getRevenuePerEvent();
        List<Booking> recentBookings = bookingDao.findAll();

        // Calculate totals
        BigDecimal totalRevenue = revenueReports.stream()
                .map(RevenueReport::getTotalRevenue)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        int totalBookings = recentBookings.size();

        model.addAttribute("revenueReports", revenueReports);
        model.addAttribute("recentBookings", recentBookings);
        model.addAttribute("totalRevenue", totalRevenue);
        model.addAttribute("totalBookings", totalBookings);
        addSessionAttributes(model, session);

        return "admin/dashboard";
    }

    /**
     * Show form to add a new event.
     */
    @GetMapping("/events/add")
    public String showAddEventForm(Model model, HttpSession session) {
        List<Venue> venues = eventDao.findAllVenues();
        model.addAttribute("venues", venues);
        addSessionAttributes(model, session);
        return "admin/add-event";
    }

    /**
     * Process new event creation.
     */
    @PostMapping("/events/add")
    public String addEvent(@RequestParam String eventName,
                          @RequestParam String category,
                          @RequestParam String eventDate,
                          @RequestParam String eventTime,
                          @RequestParam int venueId,
                          @RequestParam String description,
                          @RequestParam(defaultValue = "3") int generalCount,
                          @RequestParam(defaultValue = "499") double generalPrice,
                          @RequestParam(defaultValue = "3") int silverCount,
                          @RequestParam(defaultValue = "999") double silverPrice,
                          @RequestParam(defaultValue = "2") int goldCount,
                          @RequestParam(defaultValue = "1999") double goldPrice,
                          @RequestParam(defaultValue = "2") int vipCount,
                          @RequestParam(defaultValue = "4999") double vipPrice,
                          RedirectAttributes redirectAttributes) {

        // Create event
        Event event = new Event();
        event.setEventName(eventName);
        event.setCategory(category);
        event.setEventDate(LocalDate.parse(eventDate));
        event.setEventTime(LocalTime.parse(eventTime));
        event.setVenueId(venueId);
        event.setDescription(description);
        event.setActive(true);

        int eventId = eventDao.save(event);

        // Create seats for each tier
        createSeats(eventId, "General", "G", generalCount, generalPrice);
        createSeats(eventId, "Silver", "S", silverCount, silverPrice);
        createSeats(eventId, "Gold", "D", goldCount, goldPrice);
        createSeats(eventId, "VIP", "V", vipCount, vipPrice);

        redirectAttributes.addFlashAttribute("success", "Event created successfully!");
        return "redirect:/admin/dashboard";
    }

    /**
     * View all bookings (admin).
     */
    @GetMapping("/bookings")
    public String allBookings(Model model, HttpSession session) {
        List<Booking> bookings = bookingDao.findAll();
        model.addAttribute("bookings", bookings);
        addSessionAttributes(model, session);
        return "admin/bookings";
    }

    private void createSeats(int eventId, String category, String prefix, int count, double price) {
        for (int i = 1; i <= count; i++) {
            Seat seat = new Seat();
            seat.setEventId(eventId);
            seat.setSeatNumber(prefix + "-" + i);
            seat.setSeatCategory(category);
            seat.setBasePrice(BigDecimal.valueOf(price));
            seatDao.saveSeat(seat);
        }
    }

    private void addSessionAttributes(Model model, HttpSession session) {
        if (session.getAttribute("userId") != null) {
            model.addAttribute("loggedIn", true);
            model.addAttribute("userName", session.getAttribute("userName"));
            model.addAttribute("isAdmin", session.getAttribute("isAdmin"));
        } else {
            model.addAttribute("loggedIn", false);
        }
    }
}
