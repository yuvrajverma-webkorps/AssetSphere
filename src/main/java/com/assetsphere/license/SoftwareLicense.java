package com.assetsphere.license;

import jakarta.persistence.*;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;

import java.time.LocalDate;

@Entity
@Table(name = "software_licenses")
public class SoftwareLicense {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    Long id;
    @Version
    long version;
    @NotBlank
    String softwareName;

    String vendor;

    String licenseKeyRef;
    @Min(1)
    int totalSeats;
    @Min(0)
    int usedSeats;

    LocalDate expiryDate;

    public Long getId() {
        return id;
    }

    public String getSoftwareName() {
        return softwareName;
    }

    public void setSoftwareName(String v) {
        softwareName = v;
    }

    public String getVendor() {
        return vendor;
    }

    public void setVendor(String v) {
        vendor = v;
    }

    public String getLicenseKeyRef() {
        return licenseKeyRef;
    }

    public void setLicenseKeyRef(String v) {
        licenseKeyRef = v;
    }

    public int getTotalSeats() {
        return totalSeats;
    }

    public void setTotalSeats(int v) {
        totalSeats = v;
    }

    public int getUsedSeats() {
        return usedSeats;
    }

    public void setUsedSeats(int v) {
        usedSeats = v;
    }

    public LocalDate getExpiryDate() {
        return expiryDate;
    }

    public void setExpiryDate(LocalDate v) {
        expiryDate = v;
    }
}
