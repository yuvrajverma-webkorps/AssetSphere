package com.assetsphere.license;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;

import java.time.LocalDate;

@Entity
@Table(name = "license_allocations")
public class LicenseAllocation {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    Long id;
    @NotBlank
    @Column(length = 255)
    String employeeName;
    @NotBlank
    @Column(length = 100)
    String employeeId;
    @jakarta.validation.constraints.NotNull
    Long licenseId;

    LocalDate assignedOn = LocalDate.now();

    LocalDate releasedOn;

    public Long getId() {
        return id;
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

    public Long getLicenseId() {
        return licenseId;
    }

    public void setLicenseId(Long v) {
        licenseId = v;
    }

    public LocalDate getAssignedOn() {
        return assignedOn;
    }

    public LocalDate getReleasedOn() {
        return releasedOn;
    }

    public void setReleasedOn(LocalDate v) {
        releasedOn = v;
    }
}
