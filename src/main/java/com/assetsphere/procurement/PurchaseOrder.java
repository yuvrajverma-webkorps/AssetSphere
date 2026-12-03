package com.assetsphere.procurement;

import jakarta.persistence.*;

import java.time.Instant;

@Entity
@Table(name = "purchase_orders")
public class PurchaseOrder {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    Long id;

    Long requestId;
    @Column(unique = true, nullable = false, length = 40)
    String orderNumber;
    @Column(length = 255)
    String vendor;
    @Column(length = 40)
    String status = "ORDERED";

    Instant orderedAt = Instant.now();

    Instant receivedAt;

    protected PurchaseOrder() {
    }

    public PurchaseOrder(Long requestId, String number, String vendor) {
        this.requestId = requestId;
        orderNumber = number;
        this.vendor = vendor;
    }

    public Long getId() {
        return id;
    }

    public Long getRequestId() {
        return requestId;
    }

    public String getOrderNumber() {
        return orderNumber;
    }

    public String getVendor() {
        return vendor;
    }

    public String getStatus() {
        return status;
    }

    public Instant getOrderedAt() {
        return orderedAt;
    }

    public Instant getReceivedAt() {
        return receivedAt;
    }
}
