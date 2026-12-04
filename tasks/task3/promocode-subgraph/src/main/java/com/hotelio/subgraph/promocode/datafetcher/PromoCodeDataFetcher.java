package com.hotelio.subgraph.promocode.datafetcher;

import com.netflix.graphql.dgs.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.client.RestTemplate;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@DgsComponent
public class PromoCodeDataFetcher {

    private static final Logger log = LoggerFactory.getLogger(PromoCodeDataFetcher.class);
    private final RestTemplate restTemplate = new RestTemplate();
    @Value("${monolith.url}")
    private String monolithUrl;

    @DgsEntityFetcher(name = "Booking")
    public Map<String, Object> resolveBookingReference(Map<String, Object> values) {
        return values;
    }

    @DgsData(parentType = "Booking", field = "discountPercent")
    public Double discountPercent(DgsDataFetchingEnvironment dfe) {
        Map<String, Object> booking = dfe.getSource();
        String promoCode = (String) booking.get("promoCode");
        if (promoCode == null || promoCode.isBlank()) {
            return 0.0;
        }
        Map<String, Object> promo = fetchPromoFromMonolith(promoCode);
        if (promo != null && Boolean.TRUE.equals(promo.get("active"))) {
            double discount = ((Number) promo.getOrDefault("discount", promo.getOrDefault("discountPercent", 0))).doubleValue();
            log.info("Overridden discountPercent for promoCode={}: {}", promoCode, discount);
            return discount;
        }
        return 0.0;
    }

    @DgsData(parentType = "Booking", field = "discountInfo")
    public Map<String, Object> discountInfo(DgsDataFetchingEnvironment dfe) {
        Map<String, Object> booking = dfe.getSource();
        String promoCode = (String) booking.get("promoCode");
        return buildDiscountInfo(promoCode);
    }

    @DgsQuery
    public Map<String, Object> validatePromoCode(
            @InputArgument String code,
            @InputArgument String hotelId
    ) {
        return buildDiscountInfo(code);
    }

    @DgsQuery
    public List<Map<String, Object>> activePromoCodes() {
        return List.of(buildDiscountInfo("TESTCODE1"));
    }

    @SuppressWarnings("unchecked")
    private Map<String, Object> fetchPromoFromMonolith(String code) {
        if (code == null || code.isBlank()) return null;
        try {
            return restTemplate.getForObject(monolithUrl + "/api/promos/{code}", Map.class, code);
        } catch (Exception e) {
            log.warn("Promo code {} not found in monolith: {}", code, e.getMessage());
            return null;
        }
    }

    private Map<String, Object> buildDiscountInfo(String code) {
        Map<String, Object> promo = fetchPromoFromMonolith(code);
        boolean isValid = promo != null && Boolean.TRUE.equals(promo.get("active"));
        double discount = isValid
                ? ((Number) promo.getOrDefault("discount", promo.getOrDefault("discountPercent", 0))).doubleValue()
                : 0.0;

        Map<String, Object> info = new HashMap<>();
        info.put("isValid", isValid);
        info.put("originalDiscount", discount);
        info.put("finalDiscount", discount);
        info.put("description", promo != null ? String.valueOf(promo.getOrDefault("description", "Promo discount")) : "No promo code applied");
        info.put("expiresAt", promo != null && promo.get("validUntil") != null ? String.valueOf(promo.get("validUntil")) : null);
        info.put("applicableHotels", List.of());
        return info;
    }
    
}
