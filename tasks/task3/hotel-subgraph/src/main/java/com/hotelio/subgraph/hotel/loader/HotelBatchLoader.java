package com.hotelio.subgraph.hotel.loader;

import com.netflix.graphql.dgs.DgsDataLoader;
import org.dataloader.MappedBatchLoader;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.client.RestTemplate;

import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionStage;

@DgsDataLoader(name = "hotelsLoader")
public class HotelBatchLoader implements MappedBatchLoader<String, Map<String, Object>> {
    
    @Value("${monolith.url}")
    private String monolithUrl;
    private static final Logger log = LoggerFactory.getLogger(HotelBatchLoader.class);
    private final RestTemplate restTemplate = new RestTemplate();

    @Override
    @SuppressWarnings("unchecked")
    public CompletionStage<Map<String, Map<String, Object>>> load(Set<String> hotelIds) {
        return CompletableFuture.supplyAsync(() -> {
            log.info("Batch loading hotels for unique IDs (N+1 prevented): {}", hotelIds);
            Map<String, Map<String, Object>> result = new HashMap<>();
            for (String id : hotelIds) {
                try {
                    Map<String, Object> hotel = restTemplate.getForObject(
                            monolithUrl + "/api/hotels/{id}", Map.class, id
                    );
                    if (hotel != null) {
                        result.put(id, hotel);
                    }
                } catch (Exception e) {
                    log.warn("Failed to load hotel id={}: {}", id, e.getMessage());
                }
            }
            return result;
        });
    }
}
