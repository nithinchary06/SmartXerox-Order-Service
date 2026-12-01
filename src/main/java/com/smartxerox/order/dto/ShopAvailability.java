package com.smartxerox.order.dto;

import java.util.UUID;
public record ShopAvailability(UUID shopId, String shopCode, String status, boolean acceptingOrders) {}
