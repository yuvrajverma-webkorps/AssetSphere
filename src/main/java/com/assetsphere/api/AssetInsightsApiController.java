package com.assetsphere.api;

import com.assetsphere.api.dto.ApiResponse;
import com.assetsphere.asset.Asset;
import com.assetsphere.asset.AssetHistoryRepository;
import com.assetsphere.asset.AssetRepository;
import com.assetsphere.financial.DepreciationService;
import com.assetsphere.license.LicenseAllocationRepository;
import com.assetsphere.license.LicenseRepository;
import com.assetsphere.procurement.PurchaseOrderRepository;
import jakarta.validation.constraints.Min;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/v1")
@Validated
public class AssetInsightsApiController {

    private final AssetRepository assets;

    private final AssetHistoryRepository history;

    private final LicenseRepository licenses;

    private final LicenseAllocationRepository licenseAssignments;

    private final PurchaseOrderRepository orders;

    private final DepreciationService depreciation;

    public AssetInsightsApiController(AssetRepository assets, AssetHistoryRepository history,
                                      LicenseRepository licenses, LicenseAllocationRepository licenseAssignments,
                                      PurchaseOrderRepository orders, DepreciationService depreciation) {
        this.assets = assets;
        this.history = history;
        this.licenses = licenses;
        this.licenseAssignments = licenseAssignments;
        this.orders = orders;
        this.depreciation = depreciation;
    }

    @GetMapping("/assets/{id}/history")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','IT_ADMIN','ASSET_MANAGER','IT_SUPPORT') or hasAuthority('PERM_AUDIT_READ')")
    ApiResponse<?> assetHistory(@PathVariable @Min(1) long id) {
        if (!assets.existsById(id)) throw new java.util.NoSuchElementException();
        return ApiResponse.ok("Asset history", history.findByAssetIdOrderByOccurredAtDesc(id));
    }

    @GetMapping("/warranty-alerts")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','IT_ADMIN','ASSET_MANAGER') or hasAuthority('PERM_REPORT_READ')")
    ApiResponse<?> warrantyAlerts(@RequestParam(defaultValue = "30") @Min(0) int withinDays) {
        LocalDate today = LocalDate.now(), until = today.plusDays(Math.min(withinDays, 3650));
        var results = new java.util.ArrayList<ExpiryAlert>();
        for (Asset asset : assets.findAll()) {
            if (inWindow(asset.getWarrantyEnd(), today, until)) results.add(new ExpiryAlert("WARRANTY",
                asset.getId(),
                asset.getAssetTag(),
                asset.getWarrantyEnd(),
                java.time.temporal.ChronoUnit.DAYS.between(today, asset.getWarrantyEnd())));
            if (inWindow(asset.getAmcEnd(), today, until)) results.add(new ExpiryAlert("AMC",
                asset.getId(),
                asset.getAssetTag(),
                asset.getAmcEnd(),
                java.time.temporal.ChronoUnit.DAYS.between(today, asset.getAmcEnd())));
        }
        for (var license : licenses.findAll())
            if (inWindow(license.getExpiryDate(), today, until)) results.add(new ExpiryAlert("LICENSE",
                license.getId(),
                license.getSoftwareName(),
                license.getExpiryDate(),
                java.time.temporal.ChronoUnit.DAYS.between(today, license.getExpiryDate())));
        return ApiResponse.ok("Upcoming warranty, AMC and license expiries",
            results.stream().sorted(java.util.Comparator.comparing(ExpiryAlert::expiresOn)).toList());
    }

    @GetMapping("/license-assignments")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','IT_ADMIN') or hasAuthority('PERM_LICENSE_ADMIN')")
    ApiResponse<?> licenseAssignments() {
        return ApiResponse.ok("License assignments", licenseAssignments.findAll());
    }

    @GetMapping("/purchase-orders")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','IT_ADMIN','FINANCE_ADMIN') or hasAuthority('PERM_FINANCE_APPROVE')")
    ApiResponse<?> purchaseOrders() {
        return ApiResponse.ok("Purchase orders", orders.findAll());
    }

    @GetMapping("/depreciation")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','FINANCE_ADMIN') or hasAuthority('PERM_DEPRECIATION_ADMIN')")
    ApiResponse<?> depreciationReport(@RequestParam(required = false) LocalDate asOf) {
        LocalDate date = asOf == null ? LocalDate.now() : asOf;
        List<DepreciationRow> rows = assets.findAll().stream().map(asset -> {
            LocalDate acquired = asset.getPurchaseDate() == null ? date : asset.getPurchaseDate();
            return new DepreciationRow(asset.getId(), asset.getAssetTag(), asset.getName(), asset.getPurchasePrice(),
                asset.getResidualValue(), depreciation.bookValue(asset.getPurchasePrice(), asset.getResidualValue(),
                asset.getUsefulLifeYears(), acquired, date), date);
        }).toList();
        return ApiResponse.ok("Depreciation report", rows);
    }

    private boolean inWindow(LocalDate value, LocalDate today, LocalDate until) {
        return value != null && !value.isBefore(today) && !value.isAfter(until);
    }

    public record ExpiryAlert(String type, Long id, String item, LocalDate expiresOn, long daysRemaining) {

    }

    public record DepreciationRow(Long assetId, String assetTag, String name, BigDecimal purchasePrice,
                                  BigDecimal residualValue, BigDecimal bookValue, LocalDate asOf) {

    }
}
