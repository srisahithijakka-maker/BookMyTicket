package com.ticketbooking.model;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * POJO for the revenue_per_event VIEW result.
 * This maps directly to the SQL view columns.
 */
public class RevenueReport {
    private int eventId;
    private String eventName;
    private String category;
    private LocalDate eventDate;
    private String venueName;
    private String city;
    private int totalBookings;
    private BigDecimal totalRevenue;
    private BigDecimal baseRevenue;
    private BigDecimal gstCollected;

    public int getEventId() { return eventId; }
    public void setEventId(int eventId) { this.eventId = eventId; }

    public String getEventName() { return eventName; }
    public void setEventName(String eventName) { this.eventName = eventName; }

    public String getCategory() { return category; }
    public void setCategory(String category) { this.category = category; }

    public LocalDate getEventDate() { return eventDate; }
    public void setEventDate(LocalDate eventDate) { this.eventDate = eventDate; }

    public String getVenueName() { return venueName; }
    public void setVenueName(String venueName) { this.venueName = venueName; }

    public String getCity() { return city; }
    public void setCity(String city) { this.city = city; }

    public int getTotalBookings() { return totalBookings; }
    public void setTotalBookings(int totalBookings) { this.totalBookings = totalBookings; }

    public BigDecimal getTotalRevenue() { return totalRevenue; }
    public void setTotalRevenue(BigDecimal totalRevenue) { this.totalRevenue = totalRevenue; }

    public BigDecimal getBaseRevenue() { return baseRevenue; }
    public void setBaseRevenue(BigDecimal baseRevenue) { this.baseRevenue = baseRevenue; }

    public BigDecimal getGstCollected() { return gstCollected; }
    public void setGstCollected(BigDecimal gstCollected) { this.gstCollected = gstCollected; }
}
