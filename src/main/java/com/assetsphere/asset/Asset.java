package com.assetsphere.asset;

import jakarta.persistence.*;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

@Entity
@Table(name = "assets", indexes = @Index(name = "idx_asset_status", columnList = "status"))
public class Asset {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Version
    private long version;
    @NotBlank
    @Column(nullable = false, unique = true, length = 40)
    private String assetTag;
    @NotBlank
    @Column(nullable = false, length = 255)
    private String name;
    @NotBlank
    @Column(nullable = false, length = 120)
    private String category;
    @Column(length = 120)
    private String brand;
    @Column(length = 120)
    private String model;
    @Column(length = 160)
    private String serialNumber;
    @Column(length = 255)
    private String vendor;
    @Column(length = 255)
    private String location;

    private LocalDate purchaseDate;
    @jakarta.validation.constraints.NotNull
    @DecimalMin("0.0")
    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal purchasePrice = BigDecimal.ZERO;
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 32)
    private AssetStatus status = AssetStatus.AVAILABLE;

    private LocalDate warrantyEnd;

    private String amcProvider;

    private String amcContract;

    private LocalDate amcEnd;

    private int usefulLifeYears = 5;
    @Column(precision = 12, scale = 2)
    private BigDecimal residualValue = BigDecimal.ZERO;
    @Column(nullable = false, updatable = false)
    private Instant createdAt = Instant.now();

    public Long getId() {
        return id;
    }

    public String getAssetTag() {
        return assetTag;
    }

    public void setAssetTag(String v) {
        assetTag = v;
    }

    public String getName() {
        return name;
    }

    public void setName(String v) {
        name = v;
    }

    public String getCategory() {
        return category;
    }

    public void setCategory(String v) {
        category = v;
    }

    public String getBrand() {
        return brand;
    }

    public void setBrand(String v) {
        brand = v;
    }

    public String getModel() {
        return model;
    }

    public void setModel(String v) {
        model = v;
    }

    public String getSerialNumber() {
        return serialNumber;
    }

    public void setSerialNumber(String v) {
        serialNumber = v;
    }

    public String getVendor() {
        return vendor;
    }

    public void setVendor(String v) {
        vendor = v;
    }

    public String getLocation() {
        return location;
    }

    public void setLocation(String v) {
        location = v;
    }

    public LocalDate getPurchaseDate() {
        return purchaseDate;
    }

    public void setPurchaseDate(LocalDate v) {
        purchaseDate = v;
    }

    public BigDecimal getPurchasePrice() {
        return purchasePrice;
    }

    public void setPurchasePrice(BigDecimal v) {
        purchasePrice = v;
    }

    public AssetStatus getStatus() {
        return status;
    }

    public void setStatus(AssetStatus v) {
        status = v;
    }

    public LocalDate getWarrantyEnd() {
        return warrantyEnd;
    }

    public void setWarrantyEnd(LocalDate v) {
        warrantyEnd = v;
    }

    public int getUsefulLifeYears() {
        return usefulLifeYears;
    }

    public void setUsefulLifeYears(int v) {
        usefulLifeYears = v;
    }

    public BigDecimal getResidualValue() {
        return residualValue;
    }

    public void setResidualValue(BigDecimal v) {
        residualValue = v;
    }

    public String getAmcProvider() {
        return amcProvider;
    }

    public void setAmcProvider(String v) {
        amcProvider = v;
    }

    public String getAmcContract() {
        return amcContract;
    }

    public void setAmcContract(String v) {
        amcContract = v;
    }

    public LocalDate getAmcEnd() {
        return amcEnd;
    }

    public void setAmcEnd(LocalDate v) {
        amcEnd = v;
    }
}
