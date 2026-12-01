package com.smartxerox.order.controller;

import com.smartxerox.order.dto.CreateOrderRequest;
import com.smartxerox.order.dto.CreateOrderResponse;
import com.smartxerox.order.dto.OrderResponse;
import com.smartxerox.order.dto.UpdateOrderStatusRequest;
import com.smartxerox.order.dto.UpdatePaymentStatusRequest;
import com.smartxerox.order.service.OrderService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/orders")
public class OrderController {
    private final OrderService service;
    public OrderController(OrderService service) { this.service = service; }

    @PostMapping
    public ResponseEntity<CreateOrderResponse> create(@Valid @RequestBody CreateOrderRequest request) {
        return ResponseEntity.status(201).body(service.create(request));
    }

    @GetMapping("/internal/{orderId}")
    public OrderResponse getInternal(@PathVariable UUID orderId) { return service.getInternal(orderId); }

    @GetMapping("/{orderId}")
    public OrderResponse get(@PathVariable UUID orderId, @RequestHeader(name = "X-Order-Access-Token", required = false) String token) {
        return service.get(orderId, token);
    }

    @PatchMapping("/{orderId}/payment")
    public OrderResponse updatePayment(@PathVariable UUID orderId, @Valid @RequestBody UpdatePaymentStatusRequest request) {
        return service.updatePayment(orderId, request.status());
    }

    @PatchMapping("/{orderId}/status")
    public OrderResponse updateStatus(@PathVariable UUID orderId, @Valid @RequestBody UpdateOrderStatusRequest request) {
        return service.updateStatus(orderId, request.status());
    }

    @GetMapping("/shop/{shopId}")
    public List<OrderResponse> listByShop(@PathVariable UUID shopId) { return service.listByShop(shopId); }
}
