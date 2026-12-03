package com.assetsphere.asset;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;

import java.time.Instant;
import java.time.LocalDate;

@Entity
@Table(name = "asset_allocations")
public class Allocation {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private Long assetId;
    @NotBlank
    @Column(length = 255)
    private String employeeName;
    @NotBlank
    @Column(length = 100)
    private String employeeId;

    private LocalDate allocationDate = LocalDate.now();

    private LocalDate expectedReturnDate;

    private LocalDate actualReturnDate;
    @Column(length = 80)
    private String returnCondition;
    @Column(columnDefinition = "text")
    private String remarks;

    private boolean active = true;

    private boolean acknowledged;
    @Column(nullable = false)
    private Instant createdAt = Instant.now();

    public Long getId() {
        return id;
    }

    public Long getAssetId() {
        return assetId;
    }

    public void setAssetId(Long v) {
        assetId = v;
    }

    public String getEmployeeName() {
        return employeeName;
    }

    public void setEmployeeName(String v) {
        employeeName = v;
    }

    public String getEmployeeId() {
        return employeeId;
    }

    public void setEmployeeId(String v) {
        employeeId = v;
    }

    public LocalDate getAllocationDate() {
        return allocationDate;
    }

    public void setAllocationDate(LocalDate v) {
        allocationDate = v;
    }

    public LocalDate getExpectedReturnDate() {
        return expectedReturnDate;
    }

    public void setExpectedReturnDate(LocalDate v) {
        expectedReturnDate = v;
    }

    public LocalDate getActualReturnDate() {
        return actualReturnDate;
    }

    public void setActualReturnDate(LocalDate v) {
        actualReturnDate = v;
    }

    public String getReturnCondition() {
        return returnCondition;
    }

    public void setReturnCondition(String v) {
        returnCondition = v;
    }

    public String getRemarks() {
        return remarks;
    }

    public void setRemarks(String v) {
        remarks = v;
    }

    public boolean isActive() {
        return active;
    }

    public void setActive(boolean v) {
        active = v;
    }

    public boolean isAcknowledged() {
        return acknowledged;
    }

    public void setAcknowledged(boolean v) {
        acknowledged = v;
    }
}
