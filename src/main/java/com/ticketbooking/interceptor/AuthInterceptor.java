package com.ticketbooking.interceptor;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

/**
 * Simple session-based authentication interceptor.
 * Checks if user is logged in before accessing protected routes.
 */
@Component
public class AuthInterceptor implements HandlerInterceptor {

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response,
                            Object handler) throws Exception {

        String uri = request.getRequestURI();

        // Public pages don't need auth
        if (uri.equals("/") || uri.equals("/login") || uri.equals("/signup")
            || uri.startsWith("/css") || uri.equals("/events")) {
            return true;
        }

        // Allow viewing individual event details without login
        if (uri.matches("/events/\\d+")) {
            return true;
        }

        HttpSession session = request.getSession(false);
        if (session == null || session.getAttribute("userId") == null) {
            response.sendRedirect("/login?redirect=" + uri);
            return false;
        }

        // Admin-only pages
        if (uri.startsWith("/admin")) {
            Boolean isAdmin = (Boolean) session.getAttribute("isAdmin");
            if (isAdmin == null || !isAdmin) {
                response.sendRedirect("/events?error=access_denied");
                return false;
            }
        }

        return true;
    }
}
