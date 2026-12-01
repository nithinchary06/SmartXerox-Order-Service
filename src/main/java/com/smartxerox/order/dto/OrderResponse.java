package com.smartxerox.order.dto;

import com.smartxerox.order.enums.OrderStatus;
import com.smartxerox.order.enums.PaymentStatus;
import java.time.Instant;
import java.util.UUID;
public record OrderResponse(UUID orderId, UUID shopId, UUID documentId, String documentSha256,
                           OrderStatus status, PaymentStatus paymentStatus, QuoteSnapshot quote,
                           String customerPhone, Instant createdAt, Instant updatedAt) {}
