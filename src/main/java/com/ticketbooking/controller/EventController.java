package com.ticketbooking.controller;

import com.ticketbooking.dao.EventDao;
import com.ticketbooking.dao.SeatDao;
import com.ticketbooking.model.Event;
import com.ticketbooking.model.Seat;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

import jakarta.servlet.http.HttpSession;
import java.util.*;
import java.util.stream.Collectors;

/**
 * Controller for browsing events and viewing seat maps.
 */
@Controller
public class EventController {

    private final EventDao eventDao;
    private final SeatDao seatDao;

    public EventController(EventDao eventDao, SeatDao seatDao) {
        this.eventDao = eventDao;
        this.seatDao = seatDao;
    }

    /**
     * Home page - redirects to events listing.
     */
    @GetMapping("/")
    public String home() {
        return "redirect:/events";
    }

    /**
     * Browse all active events.
     * Displays event cards with venue, city, date, and starting price.
     */
    @GetMapping("/events")
    public String listEvents(Model model, HttpSession session) {
        List<Event> events = eventDao.findAllActiveEvents();
        model.addAttribute("events", events);
        addSessionAttributes(model, session);
        return "events";
    }

    /**
     * View a single event's details and seat map.
     * Seats are grouped by category (VIP, Gold, Silver, General)
     * and color-coded based on availability.
     */
    @GetMapping("/events/{id}")
    public String viewEvent(@PathVariable("id") int eventId, Model model, HttpSession session) {
        Optional<Event> eventOpt = eventDao.findById(eventId);

        if (eventOpt.isEmpty()) {
            return "redirect:/events";
        }

        Event event = eventOpt.get();
        List<Seat> seats = seatDao.findSeatsByEventId(eventId);

        // Group seats by category for the seat map display
        Map<String, List<Seat>> seatsByCategory = seats.stream()
                .collect(Collectors.groupingBy(Seat::getSeatCategory,
                        LinkedHashMap::new, Collectors.toList()));

        model.addAttribute("event", event);
        model.addAttribute("seats", seats);
        model.addAttribute("seatsByCategory", seatsByCategory);
        addSessionAttributes(model, session);

        return "event-detail";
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
