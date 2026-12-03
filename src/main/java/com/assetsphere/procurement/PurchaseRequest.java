package com.assetsphere.procurement;

import jakarta.persistence.*;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;

import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "purchase_requests")
public class PurchaseRequest {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    Long id;
    @Column(length = 255)
    String requestedBy;
    @Column(length = 255)
    String vendor;
    @NotBlank
    @Column(columnDefinition = "text")
    String description;
    @Min(1)
    int quantity = 1;
    @DecimalMin("0.0")
    @Column(precision = 12, scale = 2)
    BigDecimal estimatedCost;
    @Column(length = 40)
    String status = "PENDING";
    @Column(nullable = false)
    Instant createdAt = Instant.now();
    @Column(length = 255)
    String approvedBy;

    Instant approvedAt;

    public Long getId() {
        return id;
    }

    public String getRequestedBy() {
        return requestedBy;
    }

    public void setRequestedBy(String v) {
        requestedBy = v;
    }

    public String getVendor() {
        return vendor;
    }

    public void setVendor(String v) {
        vendor = v;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String v) {
        description = v;
    }

    public int getQuantity() {
        return quantity;
    }

    public void setQuantity(int v) {
        quantity = v;
    }

    public BigDecimal getEstimatedCost() {
        return estimatedCost;
    }

    public void setEstimatedCost(BigDecimal v) {
        estimatedCost = v;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String v) {
        status = v;
    }

    public String getApprovedBy() {
        return approvedBy;
    }

    public void setApprovedBy(String v) {
        approvedBy = v;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
