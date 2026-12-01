package com.smartxerox.order.service;

import com.smartxerox.order.client.DocumentClient;
import com.smartxerox.order.client.ExternalServiceException;
import com.smartxerox.order.client.PricingClient;
import com.smartxerox.order.client.ShopClient;
import com.smartxerox.order.dto.*;
import com.smartxerox.order.entity.OrderRecord;
import com.smartxerox.order.enums.OrderStatus;
import com.smartxerox.order.enums.PaymentStatus;
import com.smartxerox.order.repository.OrderRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.HexFormat;
import java.util.List;
import java.util.UUID;

@Service
@Transactional
public class OrderService {
    private static final SecureRandom RANDOM = new SecureRandom();
    private final OrderRepository repository;
    private final ShopClient shops;
    private final DocumentClient documents;
    private final PricingClient pricing;

    public OrderService(OrderRepository repository, ShopClient shops, DocumentClient documents, PricingClient pricing) {
        this.repository = repository; this.shops = shops; this.documents = documents; this.pricing = pricing;
    }

    public CreateOrderResponse create(CreateOrderRequest request) {
        ShopAvailability shop = shops.getAvailability(request.shopId());
        if (shop == null || !request.shopId().equals(shop.shopId())) throw new ExternalServiceException("Shop service returned invalid shop data", null);
        if (!shop.acceptingOrders()) throw new OrderConflictException("Shop is not accepting orders");

        DocumentMetadata document = documents.getMetadata(request.documentId());
        if (document == null || !request.documentId().equals(document.id())) throw new ExternalServiceException("Document service returned invalid document data", null);
        if (!"CLEAN".equalsIgnoreCase(document.scanStatus())) throw new InvalidOrderException("Document is not cleared for printing");
        if (document.pageCount() < 1 || document.pageCount() > 500) throw new InvalidOrderException("Document page count is invalid");
        int selectedPages = request.selectedPageCount() == null ? document.pageCount() : request.selectedPageCount();
        if (selectedPages < 1 || selectedPages > document.pageCount()) throw new InvalidOrderException("Selected page count must be within document page count");

        PricingQuoteRequest quoteRequest = new PricingQuoteRequest(request.shopId(), document.pageCount(), request.copies(),
                selectedPages, request.paperSize(), request.sides(), request.color());
        PricingQuoteResponse quote = pricing.quote(quoteRequest);
        validateQuote(quote, request, document, selectedPages);

        String accessToken = generateToken();
        OrderRecord order = new OrderRecord();
        order.setId(UUID.randomUUID());
        order.setShopId(request.shopId());
        order.setDocumentId(request.documentId());
        order.setDocumentSha256(document.sha256());
        order.setDocumentPageCount(document.pageCount());
        order.setSelectedPageCount(selectedPages);
        order.setCopies(request.copies());
        order.setColor(request.color());
        order.setPaperSize(request.paperSize());
        order.setSides(request.sides());
        order.setCurrency(quote.currency());
        order.setPrintingCharge(quote.printingCharge());
        order.setPaperCharge(quote.paperCharge());
        order.setSubtotal(quote.subtotal());
        order.setTaxPercent(quote.taxPercent());
        order.setTaxAmount(quote.taxAmount());
        order.setTotal(quote.total());
        order.setStatus(OrderStatus.AWAITING_PAYMENT);
        order.setPaymentStatus(PaymentStatus.PENDING);
        order.setCustomerPhone(request.customerPhone());
        order.setAccessTokenHash(hash(accessToken));
        OrderRecord saved = repository.save(order);
        return new CreateOrderResponse(toResponse(saved), accessToken);
    }

    @Transactional(readOnly = true)
    public OrderResponse get(UUID orderId, String accessToken) {
        OrderRecord order = find(orderId);
        if (accessToken == null || accessToken.isBlank() || !MessageDigest.isEqual(
                order.getAccessTokenHash().getBytes(StandardCharsets.UTF_8), hash(accessToken).getBytes(StandardCharsets.UTF_8))) {
            throw new OrderAccessException("Valid order access token required");
        }
        return toResponse(order);
    }

    public OrderResponse updatePayment(UUID orderId, PaymentStatus next) {
        OrderRecord order = find(orderId);
        PaymentStatus current = order.getPaymentStatus();
        boolean valid = ((current == PaymentStatus.PENDING || current == PaymentStatus.FAILED) && (next == PaymentStatus.VERIFIED || next == PaymentStatus.FAILED || next == PaymentStatus.PENDING))
                || (current == PaymentStatus.VERIFIED && next == PaymentStatus.REFUND_PENDING)
                || (current == PaymentStatus.REFUND_PENDING && next == PaymentStatus.REFUNDED);
        if (!valid) throw new OrderConflictException("Invalid payment state transition");
        if (next == PaymentStatus.VERIFIED && order.getStatus() != OrderStatus.AWAITING_PAYMENT)
            throw new OrderConflictException("Payment cannot be verified for a cancelled or already processed order");
        if (next == PaymentStatus.REFUND_PENDING && order.getStatus() == OrderStatus.AWAITING_PAYMENT)
            throw new OrderConflictException("Refund cannot be initiated before payment verification");
        if (next == PaymentStatus.REFUNDED && order.getStatus() != OrderStatus.CANCELLED && order.getStatus() != OrderStatus.FAILED)
            throw new OrderConflictException("Order must be cancelled or failed before refund completion");
        order.setPaymentStatus(next);
        if (next == PaymentStatus.VERIFIED && order.getStatus() == OrderStatus.AWAITING_PAYMENT) order.setStatus(OrderStatus.PAID);
        return toResponse(repository.save(order));
    }

    public OrderResponse updateStatus(UUID orderId, OrderStatus next) {
        OrderRecord order = find(orderId);
        OrderStatus current = order.getStatus();
        boolean valid = switch (current) {
            case AWAITING_PAYMENT -> next == OrderStatus.CANCELLED;
            case PAID -> next == OrderStatus.QUEUED || next == OrderStatus.CANCELLED;
            case QUEUED -> next == OrderStatus.PRINTING || next == OrderStatus.FAILED || next == OrderStatus.CANCELLED;
            case PRINTING -> next == OrderStatus.READY_FOR_PICKUP || next == OrderStatus.FAILED || next == OrderStatus.CANCELLED;
            case READY_FOR_PICKUP -> next == OrderStatus.COMPLETED || next == OrderStatus.CANCELLED;
            default -> false;
        };
        if (!valid) throw new OrderConflictException("Invalid order state transition");
        if (next == OrderStatus.CANCELLED && order.getPaymentStatus() == PaymentStatus.VERIFIED
                && order.getPaymentStatus() != PaymentStatus.REFUND_PENDING && order.getPaymentStatus() != PaymentStatus.REFUNDED) {
            throw new OrderConflictException("Paid order cancellation requires refund initiation first");
        }
        if (next == OrderStatus.FAILED && order.getPaymentStatus() == PaymentStatus.VERIFIED
                && order.getPaymentStatus() != PaymentStatus.REFUND_PENDING && order.getPaymentStatus() != PaymentStatus.REFUNDED) {
            throw new OrderConflictException("Paid order failure requires refund initiation first");
        }
        order.setStatus(next);
        return toResponse(repository.save(order));
    }

    @Transactional(readOnly = true)
    public OrderResponse getInternal(UUID orderId) { return toResponse(find(orderId)); }

    @Transactional(readOnly = true)
    public List<OrderResponse> listByShop(UUID shopId) {
        return repository.findByShopIdOrderByCreatedAtDesc(shopId).stream().map(this::toResponse).toList();
    }

    private void validateQuote(PricingQuoteResponse quote, CreateOrderRequest request,
                               DocumentMetadata document, int selectedPages) {
        int expectedImpressions = Math.multiplyExact(selectedPages, request.copies());
        int expectedSheets = Math.multiplyExact(request.sides() == com.smartxerox.order.enums.PrintSides.DUPLEX
                ? (selectedPages + 1) / 2 : selectedPages, request.copies());
        if (quote == null || !request.shopId().equals(quote.shopId())
                || quote.documentPageCount() != document.pageCount()
                || quote.selectedPageCount() != selectedPages || quote.copies() != request.copies()
                || quote.impressions() != expectedImpressions || quote.sheets() != expectedSheets
                || quote.paperSize() != request.paperSize() || quote.sides() != request.sides()
                || quote.color() != request.color() || quote.currency() == null || !quote.currency().matches("[A-Z]{3}")
                || quote.printingCharge() == null || quote.paperCharge() == null || quote.subtotal() == null
                || quote.taxPercent() == null || quote.taxAmount() == null || quote.total() == null
                || quote.printingCharge().signum() < 0 || quote.paperCharge().signum() < 0
                || quote.subtotal().signum() < 0 || quote.taxAmount().signum() < 0 || quote.total().signum() < 0
                || quote.printingCharge().add(quote.paperCharge()).compareTo(quote.subtotal()) != 0
                || quote.subtotal().add(quote.taxAmount()).compareTo(quote.total()) != 0) {
            throw new ExternalServiceException("Pricing service returned an inconsistent quote", null);
        }
    }

    private OrderRecord find(UUID id) { return repository.findById(id).orElseThrow(() -> new OrderNotFoundException("Order not found")); }
    private String generateToken() { byte[] bytes = new byte[32]; RANDOM.nextBytes(bytes); return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes); }
    private String hash(String token) {
        try { return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(token.getBytes(StandardCharsets.UTF_8))); }
        catch (Exception e) { throw new IllegalStateException("SHA-256 unavailable", e); }
    }

    private OrderResponse toResponse(OrderRecord r) {
        QuoteSnapshot quote = new QuoteSnapshot(r.getCurrency(), r.getDocumentPageCount(), r.getSelectedPageCount(),
                r.getCopies(), r.getSelectedPageCount() * r.getCopies(),
                r.getSides() == com.smartxerox.order.enums.PrintSides.DUPLEX ? ((r.getSelectedPageCount() + 1) / 2) * r.getCopies() : r.getSelectedPageCount() * r.getCopies(),
                r.isColor(), r.getPaperSize(), r.getSides(), r.getPrintingCharge(), r.getPaperCharge(),
                r.getSubtotal(), r.getTaxPercent(), r.getTaxAmount(), r.getTotal());
        return new OrderResponse(r.getId(), r.getShopId(), r.getDocumentId(), r.getDocumentSha256(),
                r.getStatus(), r.getPaymentStatus(), quote, r.getCustomerPhone(), r.getCreatedAt(), r.getUpdatedAt());
    }
}
