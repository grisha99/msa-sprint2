package com.hotelio.booking.grpc;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.hotelio.booking.client.MonolithClient;
import com.hotelio.booking.entity.BookingEntity;
import com.hotelio.booking.repository.BookingRepository;
import com.hotelio.proto.booking.*;
import io.grpc.Status;
import net.devh.boot.grpc.server.service.GrpcService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@GrpcService
public class BookingGrpcServiceImpl extends BookingServiceGrpc.BookingServiceImplBase {

    private static final Logger log = LoggerFactory.getLogger(BookingGrpcServiceImpl.class);

    private final BookingRepository bookingRepository;
    private final MonolithClient monolithClient;
    private final KafkaTemplate<String, String> kafkaTemplate;
    private final ObjectMapper objectMapper = new ObjectMapper();
    private final String kafkaTopic;

    public BookingGrpcServiceImpl(
            BookingRepository bookingRepository,
            MonolithClient monolithClient,
            KafkaTemplate<String, String> kafkaTemplate,
            @Value("${kafka.topic}") String kafkaTopic
    ) {
        this.bookingRepository = bookingRepository;
        this.monolithClient = monolithClient;
        this.kafkaTemplate = kafkaTemplate;
        this.kafkaTopic = kafkaTopic;
    }
    
    @Override
    public void createBooking(BookingRequest request, io.grpc.stub.StreamObserver<BookingResponse> responseObserver) {
        log.info("gRPC CreateBooking: userId={}, hotelId={}, promoCode={}",
                request.getUserId(), request.getHotelId(), request.getPromoCode());

        try {
            validateUser(request.getUserId());
            validateHotel(request.getHotelId());

            String status = monolithClient.getUserStatus(request.getUserId());
            double basePrice = "VIP".equalsIgnoreCase(status) ? 80.0 : 100.0;
            double discount = monolithClient.validatePromoDiscount(request.getPromoCode(), request.getUserId());
            double finalPrice = basePrice - discount;

            BookingEntity entity = new BookingEntity();
            entity.setUserId(request.getUserId());
            entity.setHotelId(request.getHotelId());
            entity.setPromoCode(request.getPromoCode().isBlank() ? null : request.getPromoCode());
            entity.setDiscountPercent(discount);
            entity.setPrice(finalPrice);

            BookingEntity saved = bookingRepository.save(entity);

            sendBookingCreatedEvent(saved);

            BookingResponse response = toProtoResponse(saved);
            responseObserver.onNext(response);
            responseObserver.onCompleted();
        } catch (IllegalArgumentException e) {
            log.warn("Validation error: {}", e.getMessage());
            responseObserver.onError(Status.INVALID_ARGUMENT.withDescription(e.getMessage()).asRuntimeException());
        } catch (Exception e) {
            log.error("Internal error during createBooking", e);
            responseObserver.onError(Status.INTERNAL.withDescription(e.getMessage()).asRuntimeException());
        }
    }

    @Override
    public void listBookings(BookingListRequest request, io.grpc.stub.StreamObserver<BookingListResponse> responseObserver) {
        List<BookingEntity> entities = (request.getUserId() == null || request.getUserId().isBlank())
                ? bookingRepository.findAll()
                : bookingRepository.findByUserId(request.getUserId());

        BookingListResponse.Builder listBuilder = BookingListResponse.newBuilder();
        for (BookingEntity e : entities) {
            listBuilder.addBookings(toProtoResponse(e));
        }

        responseObserver.onNext(listBuilder.build());
        responseObserver.onCompleted();
    }

    private void validateUser(String userId) {
        if (!monolithClient.isUserActive(userId)) {
            throw new IllegalArgumentException("User is inactive");
        }
        if (monolithClient.isUserBlacklisted(userId)) {
            throw new IllegalArgumentException("User is blacklisted");
        }
    }

    private void validateHotel(String hotelId) {
        if (!monolithClient.isHotelOperational(hotelId)) {
            throw new IllegalArgumentException("Hotel is not operational");
        }
        if (!monolithClient.isTrustedHotel(hotelId)) {
            throw new IllegalArgumentException("Hotel is not trusted based on reviews");
        }
        if (monolithClient.isHotelFullyBooked(hotelId)) {
            throw new IllegalArgumentException("Hotel is fully booked");
        }
    }

    private void sendBookingCreatedEvent(BookingEntity booking) {
        try {
            String bookingIdStr = String.valueOf(booking.getId());
            Map<String, Object> event = new HashMap<>();
            event.put("eventType", "BookingCreated");
            event.put("bookingId", bookingIdStr);
            event.put("userId", booking.getUserId());
            event.put("hotelId", booking.getHotelId());
            event.put("promoCode", booking.getPromoCode());
            event.put("discountPercent", booking.getDiscountPercent());
            event.put("price", booking.getPrice());
            event.put("createdAt", booking.getCreatedAt());

            String payload = objectMapper.writeValueAsString(event);
            kafkaTemplate.send(kafkaTopic, bookingIdStr, payload);
            log.info("Sent BookingCreated event to Kafka: {}", payload);
        } catch (Exception e) {
            log.error("Failed to publish BookingCreated event", e);
        }
    }

    private BookingResponse toProtoResponse(BookingEntity e) {
        return BookingResponse.newBuilder()
                .setId(String.valueOf(e.getId()))
                .setUserId(e.getUserId())
                .setHotelId(e.getHotelId())
                .setPromoCode(e.getPromoCode() != null ? e.getPromoCode() : "")
                .setDiscountPercent(e.getDiscountPercent())
                .setPrice(e.getPrice())
                .setCreatedAt(e.getCreatedAt())
                .build();
    }
}
