package com.smartxerox.order.client;

import com.smartxerox.order.dto.ShopAvailability;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

@Component
public class ShopClient {
    private final RestClient client;
    public ShopClient(@Value("${smartxerox.clients.shop-url}") String baseUrl) {
        client = RestClient.builder().baseUrl(baseUrl).build();
    }
    public ShopAvailability getAvailability(java.util.UUID shopId) {
        try { return client.get().uri("/api/v1/shops/{id}/availability", shopId).retrieve().body(ShopAvailability.class); }
        catch (RestClientException e) { throw new ExternalServiceException("Shop service unavailable", e); }
    }
}
