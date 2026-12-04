package com.hotelio.subgraph.booking.datafetcher;

import com.hotelio.proto.booking.BookingResponse;
import com.hotelio.subgraph.booking.client.BookingGrpcClient;
import com.netflix.graphql.dgs.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.web.bind.annotation.RequestHeader;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@DgsComponent
public class BookingDataFetcher {
    
    private static final Logger log = LoggerFactory.getLogger(BookingDataFetcher.class);
    private final BookingGrpcClient grpcClient;

    public BookingDataFetcher(BookingGrpcClient grpcClient) {
        this.grpcClient = grpcClient;
    }

    @DgsQuery
    public List<Map<String, Object>> bookingsByUser(
            @InputArgument String userId,
            @RequestHeader(value = "userid", required = false) String headerUserId
    ) {
        return fetchWithAcl(userId, headerUserId);
    }

    @DgsQuery
    public List<Map<String, Object>> userBookings(
            @InputArgument String userId,
            @RequestHeader(value = "userid", required = false) String headerUserId
    ) {
        return fetchWithAcl(userId, headerUserId);
    }

    private List<Map<String, Object>> fetchWithAcl(String requestedUserId, String headerUserId) {
        log.info("GraphQL request for userId={}, header userid={}", requestedUserId, headerUserId);

        if (headerUserId == null || headerUserId.isBlank() || !headerUserId.equals(requestedUserId)) {
            log.warn("ACL DENIED: header userid='{}' does not match requested userId='{}'", headerUserId, requestedUserId);
            throw new SecurityException("Access Denied: You can only view your own bookings (invalid or missing 'userid' header)");
        }

        List<BookingResponse> bookings = grpcClient.getBookingsByUserId(requestedUserId);
        return bookings.stream().map(this::toMap).toList();
    }

    @DgsEntityFetcher(name = "Booking")
    public Map<String, Object> resolveBookingEntity(Map<String, Object> values) {
        String id = String.valueOf(values.get("id"));
        BookingResponse b = grpcClient.getBookingById(id);
        return b != null ? toMap(b) : null;
    }

    @DgsData(parentType = "Booking", field = "hotel")
    public Map<String, Object> hotel(DgsDataFetchingEnvironment dfe) {
        Map<String, Object> booking = dfe.getSource();
        String hotelId = (String) booking.get("hotelId");
        if (hotelId == null) return null;
        return Map.of("id", hotelId);
    }

    private Map<String, Object> toMap(BookingResponse b) {
        Map<String, Object> map = new HashMap<>();
        map.put("id", b.getId());
        map.put("userId", b.getUserId());
        map.put("hotelId", b.getHotelId());
        map.put("promoCode", b.getPromoCode().isBlank() ? null : b.getPromoCode());
        map.put("discountPercent", b.getDiscountPercent());
        map.put("price", b.getPrice());
        map.put("createdAt", b.getCreatedAt());
        return map;
    }
    
}
