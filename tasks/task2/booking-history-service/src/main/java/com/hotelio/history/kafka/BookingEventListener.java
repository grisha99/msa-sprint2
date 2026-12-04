package com.hotelio.history.kafka;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.hotelio.history.entity.BookingHistoryEntity;
import com.hotelio.history.repository.BookingHistoryRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Component
public class BookingEventListener {
    private static final Logger log = LoggerFactory.getLogger(BookingEventListener.class);

    private final BookingHistoryRepository repository;
    private final ObjectMapper objectMapper = new ObjectMapper();

    public BookingEventListener(BookingHistoryRepository repository) {
        this.repository = repository;
    }

    @KafkaListener(topics = "${kafka.topic}", groupId = "booking-history-group")
    public void handleBookingCreated(String message) {
        log.info("Received event from Kafka: {}", message);
        try {
            JsonNode json = objectMapper.readTree(message);
            String bookingId = json.get("bookingId").asText();
            if (repository.existsById(bookingId)) {
                return;
            }

            String createdAt = json.get("createdAt").asText();
            BookingHistoryEntity entity = new BookingHistoryEntity();
            entity.setBookingId(bookingId);
            entity.setUserId(json.get("userId").asText());
            entity.setHotelId(json.get("hotelId").asText());
            entity.setPromoCode(json.hasNonNull("promoCode") ? json.get("promoCode").asText() : null);
            entity.setDiscountPercent(json.get("discountPercent").asDouble());
            entity.setPrice(json.get("price").asDouble());
            entity.setCreatedAt(createdAt);
            entity.setBookingDate(createdAt.substring(0, 10));

            repository.save(entity);
            log.info("Saved booking history record for bookingId={}", bookingId);
        } catch (Exception e) {
            log.error("Failed to process Kafka message: {}", message, e);
        }
    }
}
