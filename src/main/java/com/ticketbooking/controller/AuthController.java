package com.ticketbooking.controller;

import com.ticketbooking.dao.UserDao;
import com.ticketbooking.model.User;
import jakarta.servlet.http.HttpSession;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.Optional;

/**
 * Controller for user authentication: login, signup, logout.
 * Uses simple session-based auth (no JWT).
 */
@Controller
public class AuthController {

    private final UserDao userDao;

    public AuthController(UserDao userDao) {
        this.userDao = userDao;
    }

    @GetMapping("/login")
    public String showLoginPage(@RequestParam(required = false) String redirect, Model model) {
        model.addAttribute("redirect", redirect);
        return "login";
    }

    @PostMapping("/login")
    public String login(@RequestParam String email,
                       @RequestParam String password,
                       @RequestParam(required = false) String redirect,
                       HttpSession session,
                       RedirectAttributes redirectAttributes) {

        Optional<User> userOpt = userDao.findByEmail(email);

        if (userOpt.isEmpty()) {
            redirectAttributes.addFlashAttribute("error", "No account found with this email.");
            return "redirect:/login";
        }

        User user = userOpt.get();

        // Simple password check (in production, use BCrypt)
        // For this project, we compare plain text or accept any password for seeded users
        if (!checkPassword(password, user.getPasswordHash())) {
            redirectAttributes.addFlashAttribute("error", "Incorrect password.");
            return "redirect:/login";
        }

        // Set session attributes
        session.setAttribute("userId", user.getUserId());
        session.setAttribute("userName", user.getFullName());
        session.setAttribute("userEmail", user.getEmail());
        session.setAttribute("isAdmin", user.isAdmin());

        // Redirect to original page or events
        if (redirect != null && !redirect.isEmpty()) {
            return "redirect:" + redirect;
        }
        return "redirect:/events";
    }

    @GetMapping("/signup")
    public String showSignupPage() {
        return "signup";
    }

    @PostMapping("/signup")
    public String signup(@RequestParam String fullName,
                        @RequestParam String email,
                        @RequestParam String phone,
                        @RequestParam String password,
                        @RequestParam String confirmPassword,
                        HttpSession session,
                        RedirectAttributes redirectAttributes) {

        // Validation
        if (!password.equals(confirmPassword)) {
            redirectAttributes.addFlashAttribute("error", "Passwords do not match.");
            return "redirect:/signup";
        }

        String digitsOnly = phone != null ? phone.replaceAll("[^0-9]", "") : "";
        if (digitsOnly.length() < 7 || digitsOnly.length() > 15) {
            redirectAttributes.addFlashAttribute("error", "Please enter a valid contact phone number.");
            return "redirect:/signup";
        }

        if (userDao.emailExists(email)) {
            redirectAttributes.addFlashAttribute("error", "An account with this email already exists.");
            return "redirect:/signup";
        }

        // Create user (store password as-is for simplicity; use BCrypt in production)
        User user = new User();
        user.setFullName(fullName);
        user.setEmail(email);
        user.setPhone(phone);
        user.setPasswordHash(password); // In a real app, hash with BCrypt
        user.setAdmin(false);

        int userId = userDao.save(user);

        // Auto-login after signup
        session.setAttribute("userId", userId);
        session.setAttribute("userName", fullName);
        session.setAttribute("userEmail", email);
        session.setAttribute("isAdmin", false);

        return "redirect:/events";
    }

    @GetMapping("/logout")
    public String logout(HttpSession session) {
        session.invalidate();
        return "redirect:/login";
    }

    /**
     * Simple password check.
     * For seeded users with dummy hashes, accept any password.
     * For newly registered users, compare plain text.
     */
    private boolean checkPassword(String inputPassword, String storedHash) {
        // Seeded users have placeholder hashes - accept any password for demo
        if (storedHash.startsWith("$2a$10$dummy_hash")) {
            return true;
        }
        // For newly registered users, compare directly
        return inputPassword.equals(storedHash);
    }
}
