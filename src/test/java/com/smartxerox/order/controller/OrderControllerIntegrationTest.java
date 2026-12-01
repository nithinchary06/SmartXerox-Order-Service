package com.smartxerox.order.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.smartxerox.order.client.DocumentClient;
import com.smartxerox.order.client.PricingClient;
import com.smartxerox.order.client.ShopClient;
import com.smartxerox.order.dto.*;
import com.smartxerox.order.repository.OrderRepository;
import com.smartxerox.order.enums.OrderStatus;
import com.smartxerox.order.enums.PaperSize;
import com.smartxerox.order.enums.PaymentStatus;
import com.smartxerox.order.enums.PrintSides;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
class OrderControllerIntegrationTest {
    private static final String ADMIN_KEY = "test-order-key";
    @Autowired MockMvc mvc;
    @Autowired ObjectMapper mapper;
    @Autowired OrderRepository orderRepository;
    @MockitoBean ShopClient shops;
    @MockitoBean DocumentClient documents;
    @MockitoBean PricingClient pricing;

    @BeforeEach
    void setUp() {
        when(pricing.quote(any())).thenAnswer(invocation -> quoteFor(invocation.getArgument(0)));
    }

    @Test
    void healthIsPublic() throws Exception {
        mvc.perform(get("/health")).andExpect(status().isOk()).andExpect(jsonPath("$.status").value("UP"));
    }

    @Test
    void createsOrderWithServerSideQuoteAndTrackingToken() throws Exception {
        UUID shopId = UUID.randomUUID(); UUID docId = UUID.randomUUID(); configure(shopId, docId, true, "CLEAN");
        CreateOrderRequest request = request(shopId, docId, 3, 2, PaperSize.A4, PrintSides.DUPLEX, false);
        String body = mvc.perform(post("/api/v1/orders").contentType(MediaType.APPLICATION_JSON)
                .content(mapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.order.status").value("AWAITING_PAYMENT"))
                .andExpect(jsonPath("$.order.paymentStatus").value("PENDING"))
                .andExpect(jsonPath("$.order.quote.selectedPageCount").value(3))
                .andExpect(jsonPath("$.order.quote.impressions").value(6))
                .andExpect(jsonPath("$.order.quote.sheets").value(4))
                .andExpect(jsonPath("$.order.quote.total").value(5.00))
                .andExpect(jsonPath("$.accessToken").isNotEmpty())
                .andReturn().getResponse().getContentAsString();
        CreateOrderResponse response = mapper.readValue(body, CreateOrderResponse.class);

        mvc.perform(get("/api/v1/orders/" + response.order().orderId())
                .header("X-Order-Access-Token", response.accessToken()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.orderId").value(response.order().orderId().toString()));
    }

    @Test
    void trackingRejectsInvalidToken() throws Exception {
        UUID shopId = UUID.randomUUID(); UUID docId = UUID.randomUUID(); configure(shopId, docId, true, "CLEAN");
        CreateOrderResponse created = createOrder(shopId, docId);
        mvc.perform(get("/api/v1/orders/" + created.order().orderId()).header("X-Order-Access-Token", "wrong-token"))
                .andExpect(status().isUnauthorized());
        mvc.perform(get("/api/v1/orders/" + created.order().orderId()))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void closedShopPreventsOrderCreation() throws Exception {
        UUID shopId = UUID.randomUUID(); UUID docId = UUID.randomUUID(); configure(shopId, docId, false, "CLEAN");
        mvc.perform(post("/api/v1/orders").contentType(MediaType.APPLICATION_JSON)
                .content(mapper.writeValueAsString(request(shopId, docId, null, 1, PaperSize.A4, PrintSides.SIMPLEX, false))))
                .andExpect(status().isConflict());
        verify(pricing, never()).quote(any());
    }

    @Test
    void infectedDocumentPreventsOrderCreation() throws Exception {
        UUID shopId = UUID.randomUUID(); UUID docId = UUID.randomUUID(); configure(shopId, docId, true, "INFECTED");
        mvc.perform(post("/api/v1/orders").contentType(MediaType.APPLICATION_JSON)
                .content(mapper.writeValueAsString(request(shopId, docId, null, 1, PaperSize.A4, PrintSides.SIMPLEX, false))))
                .andExpect(status().isUnprocessableEntity());
        verify(pricing, never()).quote(any());
    }

    @Test
    void adminPaymentAndOrderTransitionsAreProtectedAndEnforced() throws Exception {
        UUID shopId = UUID.randomUUID(); UUID docId = UUID.randomUUID(); configure(shopId, docId, true, "CLEAN");
        CreateOrderResponse created = createOrder(shopId, docId);
        String id = created.order().orderId().toString();

        mvc.perform(patch("/api/v1/orders/" + id + "/payment").contentType(MediaType.APPLICATION_JSON)
                .content("{\"status\":\"VERIFIED\"}"))
                .andExpect(status().isUnauthorized());

        mvc.perform(patch("/api/v1/orders/" + id + "/payment").header("X-Order-Admin-Key", ADMIN_KEY)
                .contentType(MediaType.APPLICATION_JSON).content("{\"status\":\"VERIFIED\"}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("PAID"));

        mvc.perform(patch("/api/v1/orders/" + id + "/status").header("X-Order-Admin-Key", ADMIN_KEY)
                .contentType(MediaType.APPLICATION_JSON).content("{\"status\":\"QUEUED\"}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("QUEUED"));

        mvc.perform(patch("/api/v1/orders/" + id + "/status").header("X-Order-Admin-Key", ADMIN_KEY)
                .contentType(MediaType.APPLICATION_JSON).content("{\"status\":\"COMPLETED\"}"))
                .andExpect(status().isConflict());
    }

    @Test
    void fullPaidPrintLifecycleCanComplete() throws Exception {
        UUID shopId = UUID.randomUUID(); UUID docId = UUID.randomUUID(); configure(shopId, docId, true, "CLEAN");
        CreateOrderResponse created = createOrder(shopId, docId);
        String id = created.order().orderId().toString();
        patchPayment(id, "VERIFIED", 200, "PAID");
        patchStatus(id, "QUEUED", 200);
        patchStatus(id, "PRINTING", 200);
        patchStatus(id, "READY_FOR_PICKUP", 200);
        patchStatus(id, "COMPLETED", 200);
    }

    @Test
    void paidOrderCanBeCancelledOnlyAfterRefundInitiation() throws Exception {
        UUID shopId = UUID.randomUUID(); UUID docId = UUID.randomUUID(); configure(shopId, docId, true, "CLEAN");
        CreateOrderResponse created = createOrder(shopId, docId);
        String id = created.order().orderId().toString();
        patchPayment(id, "VERIFIED", 200, "PAID");
        patchStatus(id, "CANCELLED", 409);
        patchPayment(id, "REFUND_PENDING", 200, null);
        patchStatus(id, "CANCELLED", 200);
        patchPayment(id, "REFUNDED", 200, null);
    }

    private void patchPayment(String id, String status, int expectedHttp, String expectedOrderStatus) throws Exception {
        var result = mvc.perform(patch("/api/v1/orders/" + id + "/payment").header("X-Order-Admin-Key", ADMIN_KEY)
                .contentType(MediaType.APPLICATION_JSON).content("{\"status\":\"" + status + "\"}"));
        result.andExpect(status().is(expectedHttp));
        if (expectedOrderStatus != null) result.andExpect(jsonPath("$.status").value(expectedOrderStatus));
    }

    private void patchStatus(String id, String status, int expectedHttp) throws Exception {
        mvc.perform(patch("/api/v1/orders/" + id + "/status").header("X-Order-Admin-Key", ADMIN_KEY)
                .contentType(MediaType.APPLICATION_JSON).content("{\"status\":\"" + status + "\"}"))
                .andExpect(status().is(expectedHttp));
    }

    @Test
    void latePaymentVerificationAfterCancellationIsRejected() throws Exception {
        UUID shopId = UUID.randomUUID(); UUID docId = UUID.randomUUID(); configure(shopId, docId, true, "CLEAN");
        CreateOrderResponse created = createOrder(shopId, docId);
        String id = created.order().orderId().toString();
        patchStatus(id, "CANCELLED", 200);
        patchPayment(id, "VERIFIED", 409, null);
    }

    @Test
    void inconsistentPricingQuoteIsRejectedAndOrderNotPersisted() throws Exception {
        UUID shopId = UUID.randomUUID(); UUID docId = UUID.randomUUID(); configure(shopId, docId, true, "CLEAN");
        doAnswer(invocation -> {
            PricingQuoteRequest req = invocation.getArgument(0);
            return new PricingQuoteResponse(req.shopId(), "INR", req.pageCount(), 3, req.copies(), 1, 4,
                    req.color(), req.paperSize(), req.sides(), BigDecimal.ONE, BigDecimal.ONE, new BigDecimal("2.00"),
                    BigDecimal.ZERO, BigDecimal.ZERO, new BigDecimal("2.00"));
        }).when(pricing).quote(any());
        long before = orderRepository.count();
        mvc.perform(post("/api/v1/orders").contentType(MediaType.APPLICATION_JSON)
                .content(mapper.writeValueAsString(request(shopId, docId, 3, 2, PaperSize.A4, PrintSides.DUPLEX, false))))
                .andExpect(status().isBadGateway());
        assertEquals(before, orderRepository.count());
    }

    @Test
    void internalOrderLookupRequiresAdminKey() throws Exception {
        UUID shopId = UUID.randomUUID(); UUID docId = UUID.randomUUID(); configure(shopId, docId, true, "CLEAN");
        CreateOrderResponse created = createOrder(shopId, docId);
        String id = created.order().orderId().toString();
        mvc.perform(get("/api/v1/orders/internal/" + id)).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/v1/orders/internal/" + id).header("X-Order-Admin-Key", ADMIN_KEY))
                .andExpect(status().isOk()).andExpect(jsonPath("$.orderId").value(id));
    }

    @Test
    void shopOrderListRequiresAdminKey() throws Exception {
        UUID shopId = UUID.randomUUID(); UUID docId = UUID.randomUUID(); configure(shopId, docId, true, "CLEAN");
        createOrder(shopId, docId);
        mvc.perform(get("/api/v1/orders/shop/" + shopId)).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/v1/orders/shop/" + shopId).header("X-Order-Admin-Key", ADMIN_KEY))
                .andExpect(status().isOk()).andExpect(jsonPath("$[0].shopId").value(shopId.toString()));
    }

    private void configure(UUID shopId, UUID docId, boolean open, String scanStatus) {
        when(shops.getAvailability(shopId)).thenReturn(new ShopAvailability(shopId, "SX-TEST", open ? "OPEN" : "CLOSED", open));
        when(documents.getMetadata(docId)).thenReturn(new DocumentMetadata(docId, "test.pdf", "application/pdf",
                1024, "a".repeat(64), 4, scanStatus, Instant.now()));
    }

    private CreateOrderResponse createOrder(UUID shopId, UUID docId) throws Exception {
        String body = mvc.perform(post("/api/v1/orders").contentType(MediaType.APPLICATION_JSON)
                .content(mapper.writeValueAsString(request(shopId, docId, null, 1, PaperSize.A4, PrintSides.SIMPLEX, false))))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        return mapper.readValue(body, CreateOrderResponse.class);
    }

    private CreateOrderRequest request(UUID shopId, UUID docId, Integer selected, int copies,
                                       PaperSize size, PrintSides sides, boolean color) {
        return new CreateOrderRequest(shopId, docId, selected, copies, size, sides, color, null);
    }

    private PricingQuoteResponse quoteFor(PricingQuoteRequest request) {
        int selected = request.selectedPageCount() == null ? request.pageCount() : request.selectedPageCount();
        int impressions = selected * request.copies();
        int sheets = (request.sides() == PrintSides.DUPLEX ? (selected + 1) / 2 : selected) * request.copies();
        BigDecimal multiplier = request.paperSize() == PaperSize.A3 ? new BigDecimal("2.00") : BigDecimal.ONE;
        BigDecimal rate = request.color() ? new BigDecimal("3.00") : new BigDecimal("0.50");
        BigDecimal printing = rate.multiply(BigDecimal.valueOf(impressions)).multiply(multiplier);
        BigDecimal paper = new BigDecimal("0.50").multiply(BigDecimal.valueOf(sheets)).multiply(multiplier);
        BigDecimal subtotal = printing.add(paper);
        return new PricingQuoteResponse(request.shopId(), "INR", request.pageCount(), selected, request.copies(),
                impressions, sheets, request.color(), request.paperSize(), request.sides(), printing, paper,
                subtotal, BigDecimal.ZERO, BigDecimal.ZERO, subtotal);
    }
}
