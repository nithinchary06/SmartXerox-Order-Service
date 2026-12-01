package com.smartxerox.order.entity;

import com.smartxerox.order.enums.OrderStatus;
import com.smartxerox.order.enums.PaymentStatus;
import com.smartxerox.order.enums.PaperSize;
import com.smartxerox.order.enums.PrintSides;
import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "orders")
public class OrderRecord {
    @Id private UUID id;
    @Column(nullable = false) private UUID shopId;
    @Column(nullable = false) private UUID documentId;
    @Column(nullable = false, length = 64) private String documentSha256;
    @Column(nullable = false) private int documentPageCount;
    @Column(nullable = false) private int selectedPageCount;
    @Column(nullable = false) private int copies;
    @Column(nullable = false) private boolean color;
    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 8) private PaperSize paperSize;
    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 8) private PrintSides sides;
    @Column(nullable = false, length = 3) private String currency;
    @Column(nullable = false, precision = 12, scale = 2) private BigDecimal printingCharge;
    @Column(nullable = false, precision = 12, scale = 2) private BigDecimal paperCharge;
    @Column(nullable = false, precision = 12, scale = 2) private BigDecimal subtotal;
    @Column(nullable = false, precision = 8, scale = 3) private BigDecimal taxPercent;
    @Column(nullable = false, precision = 12, scale = 2) private BigDecimal taxAmount;
    @Column(nullable = false, precision = 12, scale = 2) private BigDecimal total;
    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 32) private OrderStatus status;
    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 24) private PaymentStatus paymentStatus;
    @Column(length = 20) private String customerPhone;
    @Column(nullable = false, length = 64) private String accessTokenHash;
    @Column(nullable = false, updatable = false) private Instant createdAt;
    @Column(nullable = false) private Instant updatedAt;

    @PrePersist void createDates() { Instant now = Instant.now(); createdAt = now; updatedAt = now; }
    @PreUpdate void updateDate() { updatedAt = Instant.now(); }

    public UUID getId() { return id; } public void setId(UUID id) { this.id = id; }
    public UUID getShopId() { return shopId; } public void setShopId(UUID shopId) { this.shopId = shopId; }
    public UUID getDocumentId() { return documentId; } public void setDocumentId(UUID documentId) { this.documentId = documentId; }
    public String getDocumentSha256() { return documentSha256; } public void setDocumentSha256(String value) { documentSha256 = value; }
    public int getDocumentPageCount() { return documentPageCount; } public void setDocumentPageCount(int value) { documentPageCount = value; }
    public int getSelectedPageCount() { return selectedPageCount; } public void setSelectedPageCount(int value) { selectedPageCount = value; }
    public int getCopies() { return copies; } public void setCopies(int copies) { this.copies = copies; }
    public boolean isColor() { return color; } public void setColor(boolean color) { this.color = color; }
    public PaperSize getPaperSize() { return paperSize; } public void setPaperSize(PaperSize value) { paperSize = value; }
    public PrintSides getSides() { return sides; } public void setSides(PrintSides value) { sides = value; }
    public String getCurrency() { return currency; } public void setCurrency(String currency) { this.currency = currency; }
    public BigDecimal getPrintingCharge() { return printingCharge; } public void setPrintingCharge(BigDecimal value) { printingCharge = value; }
    public BigDecimal getPaperCharge() { return paperCharge; } public void setPaperCharge(BigDecimal value) { paperCharge = value; }
    public BigDecimal getSubtotal() { return subtotal; } public void setSubtotal(BigDecimal value) { subtotal = value; }
    public BigDecimal getTaxPercent() { return taxPercent; } public void setTaxPercent(BigDecimal value) { taxPercent = value; }
    public BigDecimal getTaxAmount() { return taxAmount; } public void setTaxAmount(BigDecimal value) { taxAmount = value; }
    public BigDecimal getTotal() { return total; } public void setTotal(BigDecimal value) { total = value; }
    public OrderStatus getStatus() { return status; } public void setStatus(OrderStatus status) { this.status = status; }
    public PaymentStatus getPaymentStatus() { return paymentStatus; } public void setPaymentStatus(PaymentStatus value) { paymentStatus = value; }
    public String getCustomerPhone() { return customerPhone; } public void setCustomerPhone(String value) { customerPhone = value; }
    public String getAccessTokenHash() { return accessTokenHash; } public void setAccessTokenHash(String value) { accessTokenHash = value; }
    public Instant getCreatedAt() { return createdAt; } public Instant getUpdatedAt() { return updatedAt; }
}
