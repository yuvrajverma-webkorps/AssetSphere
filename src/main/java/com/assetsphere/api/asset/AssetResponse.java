package com.assetsphere.api.asset;

import com.assetsphere.asset.Asset;
import com.assetsphere.asset.AssetStatus;

import java.math.BigDecimal;
import java.time.LocalDate;

public record AssetResponse(Long id, String assetTag, String name, String category, String brand, String model,
                            String serialNumber, String vendor, String location, LocalDate purchaseDate,
                            BigDecimal purchasePrice, LocalDate warrantyEnd, String amcProvider, String amcContract,
                            LocalDate amcEnd, AssetStatus status, int usefulLifeYears, BigDecimal residualValue) {

    public static AssetResponse from(Asset a) {
        return new AssetResponse(a.getId(), a.getAssetTag(), a.getName(), a.getCategory(), a.getBrand(), a.getModel(),
            a.getSerialNumber(), a.getVendor(), a.getLocation(), a.getPurchaseDate(), a.getPurchasePrice(),
            a.getWarrantyEnd(), a.getAmcProvider(), a.getAmcContract(), a.getAmcEnd(), a.getStatus(),
            a.getUsefulLifeYears(), a.getResidualValue());
    }
}
