package com.smartxerox.order.dto;

import com.smartxerox.order.enums.PaymentStatus;
import jakarta.validation.constraints.NotNull;
public record UpdatePaymentStatusRequest(@NotNull PaymentStatus status) {}
