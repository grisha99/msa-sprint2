package com.hotelio.subgraph.booking.client;

import com.hotelio.proto.booking.BookingListRequest;
import com.hotelio.proto.booking.BookingResponse;
import com.hotelio.proto.booking.BookingServiceGrpc;
import io.grpc.ManagedChannel;
import io.grpc.ManagedChannelBuilder;
import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class BookingGrpcClient {
    
    @Value("${booking.grpc.host}")
    private String host;
    @Value("${booking.grpc.port}")
    private int port;
    
    private ManagedChannel channel;
    private BookingServiceGrpc.BookingServiceBlockingStub stud;
    
    @PostConstruct
    public void init() {
        this.channel = ManagedChannelBuilder.forAddress(host, port)
                .usePlaintext()
                .build();
        this.stud = BookingServiceGrpc.newBlockingStub(channel);
    }
    
    @PreDestroy
    public void shutDown() {
        if (channel != null)
            channel.shutdown();
    }
    
    public List<BookingResponse> getBookingsByUserId(String userId) {
        BookingListRequest request = BookingListRequest.newBuilder()
                .setUserId(userId)
                .build();
        
        return stud.listBookings(request).getBookingsList();
    }
    
    public BookingResponse getBookingById(String id) {
        return stud.listBookings(BookingListRequest.newBuilder().setUserId("").build())
                .getBookingsList()
                .stream()
                .filter(b -> b.getId().equals(id))
                .findFirst()
                .orElse(null);
    }
}
