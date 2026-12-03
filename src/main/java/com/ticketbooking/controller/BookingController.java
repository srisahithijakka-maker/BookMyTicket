package com.ticketbooking.controller;

import com.ticketbooking.dao.BookingDao;
import com.ticketbooking.dao.EventDao;
import com.ticketbooking.dao.SeatDao;
import com.ticketbooking.model.Booking;
import com.ticketbooking.model.Event;
import com.ticketbooking.model.Seat;
import jakarta.servlet.http.HttpSession;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.*;

/**
 * Controller for booking operations: create, view, and cancel bookings.
 */
@Controller
public class BookingController {

    private final BookingDao bookingDao;
    private final EventDao eventDao;
    private final SeatDao seatDao;

    public BookingController(BookingDao bookingDao, EventDao eventDao, SeatDao seatDao) {
        this.bookingDao = bookingDao;
        this.eventDao = eventDao;
        this.seatDao = seatDao;
    }

    /**
     * Show booking confirmation page before payment.
     * Displays selected seats with price breakdown (base + GST).
     */
    @PostMapping("/bookings/confirm")
    public String showConfirmation(@RequestParam int eventId,
                                   @RequestParam("seatIds") List<Integer> seatIds,
                                   Model model, HttpSession session) {

        Integer userId = (Integer) session.getAttribute("userId");
        if (userId == null) {
            return "redirect:/login?redirect=/events/" + eventId;
        }

        Optional<Event> eventOpt = eventDao.findById(eventId);
        if (eventOpt.isEmpty()) {
            return "redirect:/events";
        }

        // Fetch selected seats and calculate totals
        List<Seat> selectedSeats = new ArrayList<>();
        BigDecimal baseTotal = BigDecimal.ZERO;

        for (int seatId : seatIds) {
            Seat seat = seatDao.findById(seatId);
            if (seat != null) {
                selectedSeats.add(seat);
                baseTotal = baseTotal.add(seat.getBasePrice());
            }
        }

        BigDecimal gstAmount = baseTotal.multiply(new BigDecimal("0.18")).setScale(2, RoundingMode.HALF_UP);
        BigDecimal totalAmount = baseTotal.add(gstAmount);

        model.addAttribute("event", eventOpt.get());
        model.addAttribute("selectedSeats", selectedSeats);
        model.addAttribute("seatIds", seatIds);
        model.addAttribute("baseTotal", baseTotal);
        model.addAttribute("gstAmount", gstAmount);
        model.addAttribute("totalAmount", totalAmount);
        addSessionAttributes(model, session);

        return "booking-confirm";
    }

    /**
     * Process the booking (calls the JDBC transaction method).
     */
    @PostMapping("/bookings/create")
    public String createBooking(@RequestParam int eventId,
                               @RequestParam("seatIds") List<Integer> seatIds,
                               @RequestParam String paymentMethod,
                               HttpSession session,
                               RedirectAttributes redirectAttributes) {

        Integer userId = (Integer) session.getAttribute("userId");
        if (userId == null) {
            return "redirect:/login";
        }

        try {
            // This calls the JDBC transaction in BookingDao
            int bookingId = bookingDao.createBookingWithTransaction(userId, eventId, seatIds, paymentMethod);
            return "redirect:/bookings/" + bookingId;
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("error", e.getMessage());
            return "redirect:/events/" + eventId;
        }
    }

    /**
     * View booking confirmation (receipt page).
     */
    @GetMapping("/bookings/{id}")
    public String viewBooking(@PathVariable("id") int bookingId, Model model, HttpSession session) {
        Integer userId = (Integer) session.getAttribute("userId");
        if (userId == null) {
            return "redirect:/login";
        }

        Optional<Booking> bookingOpt = bookingDao.findById(bookingId);
        if (bookingOpt.isEmpty()) {
            return "redirect:/bookings";
        }

        Booking booking = bookingOpt.get();

        // Security: only allow viewing own bookings (or admin)
        Boolean isAdmin = (Boolean) session.getAttribute("isAdmin");
        if (booking.getUserId() != userId && (isAdmin == null || !isAdmin)) {
            return "redirect:/bookings";
        }

        List<Seat> seats = bookingDao.getBookingSeats(bookingId);
        booking.setSeats(seats);
        bookingDao.loadPaymentInfo(booking);

        model.addAttribute("booking", booking);
        model.addAttribute("userName", session.getAttribute("userName"));
        model.addAttribute("userEmail", session.getAttribute("userEmail"));
        addSessionAttributes(model, session);

        return "booking-receipt";
    }

    /**
     * My Bookings page - shows all bookings for logged-in user.
     */
    @GetMapping("/bookings")
    public String myBookings(Model model, HttpSession session) {
        Integer userId = (Integer) session.getAttribute("userId");
        if (userId == null) {
            return "redirect:/login";
        }

        List<Booking> bookings = bookingDao.findByUserId(userId);
        model.addAttribute("bookings", bookings);
        addSessionAttributes(model, session);

        return "my-bookings";
    }

    /**
     * Cancel a booking.
     */
    @PostMapping("/bookings/{id}/cancel")
    public String cancelBooking(@PathVariable("id") int bookingId,
                               HttpSession session,
                               RedirectAttributes redirectAttributes) {
        Integer userId = (Integer) session.getAttribute("userId");
        if (userId == null) {
            return "redirect:/login";
        }

        Optional<Booking> bookingOpt = bookingDao.findById(bookingId);
        if (bookingOpt.isPresent() && bookingOpt.get().getUserId() == userId) {
            bookingDao.cancelBooking(bookingId);
            redirectAttributes.addFlashAttribute("success", "Booking cancelled successfully.");
        }

        return "redirect:/bookings";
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
