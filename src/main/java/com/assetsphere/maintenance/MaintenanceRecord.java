package com.assetsphere.maintenance;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.time.LocalDate;

@Entity
@Table(name = "maintenance_records")
public class MaintenanceRecord {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    Long id;
    @NotNull
    Long assetId;
    @NotBlank
    @Column(length = 80)
    String maintenanceType;
    @Column(columnDefinition = "text")
    String description;
    @Column(length = 255)
    String serviceProvider;
    @Column(precision = 12, scale = 2)
    BigDecimal cost;

    LocalDate scheduledDate;

    LocalDate completedDate;
    @Column(length = 40)
    String status = "SCHEDULED";

    public Long getId() {
        return id;
    }

    public Long getAssetId() {
        return assetId;
    }

    public void setAssetId(Long v) {
        assetId = v;
    }

    public String getMaintenanceType() {
        return maintenanceType;
    }

    public void setMaintenanceType(String v) {
        maintenanceType = v;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String v) {
        description = v;
    }

    public String getServiceProvider() {
        return serviceProvider;
    }

    public void setServiceProvider(String v) {
        serviceProvider = v;
    }

    public BigDecimal getCost() {
        return cost;
    }

    public void setCost(BigDecimal v) {
        cost = v;
    }

    public LocalDate getScheduledDate() {
        return scheduledDate;
    }

    public void setScheduledDate(LocalDate v) {
        scheduledDate = v;
    }

    public LocalDate getCompletedDate() {
        return completedDate;
    }

    public void setCompletedDate(LocalDate v) {
        completedDate = v;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String v) {
        status = v;
    }
}
