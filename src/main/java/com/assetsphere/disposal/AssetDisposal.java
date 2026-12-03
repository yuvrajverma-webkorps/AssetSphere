package com.assetsphere.disposal;

import jakarta.persistence.*;

import java.math.BigDecimal;
import java.time.LocalDate;

@Entity
@Table(name = "asset_disposals")
public class AssetDisposal {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    Long id;

    Long assetId;
    @Column(columnDefinition = "text")
    String reason;
    @Column(length = 100)
    String method;

    LocalDate disposalDate;
    @Column(precision = 12, scale = 2)
    BigDecimal recoveryValue;
    @Column(length = 40)
    String status = "PENDING";
    @Column(length = 255)
    String approvedBy;

    public Long getId() {
        return id;
    }

    public Long getAssetId() {
        return assetId;
    }

    public void setAssetId(Long v) {
        assetId = v;
    }

    public String getReason() {
        return reason;
    }

    public void setReason(String v) {
        reason = v;
    }

    public String getMethod() {
        return method;
    }

    public void setMethod(String v) {
        method = v;
    }

    public LocalDate getDisposalDate() {
        return disposalDate;
    }

    public void setDisposalDate(LocalDate v) {
        disposalDate = v;
    }

    public BigDecimal getRecoveryValue() {
        return recoveryValue;
    }

    public void setRecoveryValue(BigDecimal v) {
        recoveryValue = v;
    }

    public String getStatus() {
        return status;
    }

    public String getApprovedBy() {
        return approvedBy;
    }
}
