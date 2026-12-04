package com.hotelio.booking.client;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;

import java.util.Map;

@Component
public class MonolithClient {
    
    private final RestTemplate restTemplate = new RestTemplate();
    
    private final String monolithUrl;
    
    public MonolithClient(@Value("${monolith.url}") String monolithUrl) {
        this.monolithUrl = monolithUrl;
    }

    public boolean isUserActive(String userId) {
        Boolean res = restTemplate.getForObject(monolithUrl + "/api/users/{id}/active", Boolean.class, userId);
        return Boolean.TRUE.equals(res);
    }

    public boolean isUserBlacklisted(String userId) {
        Boolean res = restTemplate.getForObject(monolithUrl + "/api/users/{id}/blacklisted", Boolean.class, userId);
        return Boolean.TRUE.equals(res);
    }

    public String getUserStatus(String userId) {
        String status = restTemplate.getForObject(monolithUrl + "/api/users/{id}/status", String.class, userId);
        return status != null ? status.replace("\"", "").trim() : "REGULAR";
    }

    public boolean isHotelOperational(String hotelId) {
        Boolean res = restTemplate.getForObject(monolithUrl + "/api/hotels/{id}/operational", Boolean.class, hotelId);
        return Boolean.TRUE.equals(res);
    }

    public boolean isHotelFullyBooked(String hotelId) {
        Boolean res = restTemplate.getForObject(monolithUrl + "/api/hotels/{id}/fully-booked", Boolean.class, hotelId);
        return Boolean.TRUE.equals(res);
    }

    public boolean isTrustedHotel(String hotelId) {
        Boolean res = restTemplate.getForObject(monolithUrl + "/api/reviews/hotel/{id}/trusted", Boolean.class, hotelId);
        return Boolean.TRUE.equals(res);
    }

    @SuppressWarnings("unchecked")
    public double validatePromoDiscount(String code, String userId) {
        if (code == null || code.isBlank()) {
            return 0.0;
        }
        try {
            String url = monolithUrl + "/api/promos/validate?code=" + code + "&userId=" + userId;
            Map<String, Object> response = restTemplate.postForObject(url, null, Map.class);
            if (response != null && response.get("discountPercent") != null) {
                return ((Number) response.get("discountPercent")).doubleValue();
            }
        } catch (Exception ignored) {
        }
        return 0.0;
    }
}
