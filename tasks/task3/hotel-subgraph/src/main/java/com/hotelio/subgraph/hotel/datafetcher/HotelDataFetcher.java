package com.hotelio.subgraph.hotel.datafetcher;

import com.netflix.graphql.dgs.*;
import org.dataloader.DataLoader;

import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

@DgsComponent
public class HotelDataFetcher {

    @DgsEntityFetcher(name = "Hotel")
    public CompletableFuture<Map<String, Object>> resolveHotelEntity(
            Map<String, Object> values,
            DgsDataFetchingEnvironment dfe
    ) {
        String id = String.valueOf(values.get("id"));
        DataLoader<String, Map<String, Object>> dataLoader = dfe.getDataLoader("hotelsLoader");
        return dataLoader.load(id);
    }

    @DgsQuery
    public CompletableFuture<List<Map<String, Object>>> hotelsByIds(
            @InputArgument List<String> ids,
            DgsDataFetchingEnvironment dfe
    ) {
        DataLoader<String, Map<String, Object>> dataLoader = dfe.getDataLoader("hotelsLoader");
        return dataLoader.loadMany(ids);
    }
    
}
