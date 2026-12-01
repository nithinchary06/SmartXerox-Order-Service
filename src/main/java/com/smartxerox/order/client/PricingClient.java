package com.smartxerox.order.client;

import com.smartxerox.order.dto.PricingQuoteRequest;
import com.smartxerox.order.dto.PricingQuoteResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

@Component
public class PricingClient {
    private final RestClient client;
    public PricingClient(@Value("${smartxerox.clients.pricing-url}") String baseUrl) {
        client = RestClient.builder().baseUrl(baseUrl).build();
    }
    public PricingQuoteResponse quote(PricingQuoteRequest request) {
        try { return client.post().uri("/api/v1/pricing/quote").body(request).retrieve().body(PricingQuoteResponse.class); }
        catch (RestClientException e) { throw new ExternalServiceException("Pricing service unavailable", e); }
    }
}
