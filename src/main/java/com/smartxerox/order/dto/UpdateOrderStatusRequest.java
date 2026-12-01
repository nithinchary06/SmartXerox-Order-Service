package com.smartxerox.order.dto;

import com.smartxerox.order.enums.OrderStatus;
import jakarta.validation.constraints.NotNull;
public record UpdateOrderStatusRequest(@NotNull OrderStatus status) {}
