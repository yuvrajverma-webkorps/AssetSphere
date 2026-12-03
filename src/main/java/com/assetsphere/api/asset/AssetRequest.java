package com.assetsphere.api.asset;

import com.assetsphere.asset.Asset;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.time.LocalDate;

public record AssetRequest(
    @NotBlank String assetTag,
    @NotBlank String name,
    @NotBlank String category,
    String brand,
    String model,
    String serialNumber,
    String vendor,
    String location,
    LocalDate purchaseDate,
    @NotNull @DecimalMin("0.0") BigDecimal purchasePrice,
    LocalDate warrantyEnd,
    String amcProvider,
    String amcContract,
    LocalDate amcEnd,
    @Min(1) int usefulLifeYears,
    @DecimalMin("0.0") BigDecimal residualValue) {

    public Asset toEntity() {
        Asset asset = new Asset();
        apply(asset);
        return asset;
    }

    public void apply(Asset asset) {
        asset.setAssetTag(assetTag);
        asset.setName(name);
        asset.setCategory(category);
        asset.setBrand(brand);
        asset.setModel(model);
        asset.setSerialNumber(serialNumber);
        asset.setVendor(vendor);
        asset.setLocation(location);
        asset.setPurchaseDate(purchaseDate);
        asset.setPurchasePrice(purchasePrice);
        asset.setWarrantyEnd(warrantyEnd);
        asset.setAmcProvider(amcProvider);
        asset.setAmcContract(amcContract);
        asset.setAmcEnd(amcEnd);
        asset.setUsefulLifeYears(usefulLifeYears);
        asset.setResidualValue(residualValue == null ? BigDecimal.ZERO : residualValue);
    }
}
