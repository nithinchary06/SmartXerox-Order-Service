package com.smartxerox.order.client;

import com.smartxerox.order.dto.DocumentMetadata;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

@Component
public class DocumentClient {
    private final RestClient client;
    private final String serviceKey;
    public DocumentClient(@Value("${smartxerox.clients.document-url}") String baseUrl,
                         @Value("${smartxerox.clients.document-key:}") String serviceKey) {
        client = RestClient.builder().baseUrl(baseUrl).build();
        this.serviceKey = serviceKey;
    }
    public DocumentMetadata getMetadata(java.util.UUID documentId) {
        try {
            return client.get().uri("/api/v1/documents/{id}", documentId)
                    .header("X-Document-Service-Key", serviceKey)
                    .retrieve().body(DocumentMetadata.class);
        } catch (RestClientException e) { throw new ExternalServiceException("Document service unavailable", e); }
    }
}
