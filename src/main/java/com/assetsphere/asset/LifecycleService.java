package com.assetsphere.asset;

import com.assetsphere.config.AssetEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;

@Service
public class LifecycleService {

    private final AssetRepository assets;

    private final AllocationRepository allocations;

    private final AssetHistoryRepository history;

    private final AssetEventPublisher events;

    private final com.assetsphere.admin.EmployeeRepository employees;

    public LifecycleService(AssetRepository a,
                            AllocationRepository l,
                            AssetHistoryRepository h,
                            AssetEventPublisher events,
                            com.assetsphere.admin.EmployeeRepository employees) {
        assets = a;
        allocations = l;
        history = h;
        this.events = events;
        this.employees = employees;
    }

    @Transactional
    public Allocation allocate(Allocation x) {
        if (allocations.existsByAssetIdAndActiveTrue(x.getAssetId()))
            throw new IllegalStateException("Asset already has an active allocation");
        var employee = employees.findByEmployeeNumber(x.getEmployeeId()).filter(com.assetsphere.admin.Employee::isActive).orElseThrow(
            () -> new IllegalStateException("Employee ID is unknown or inactive"));
        x.setEmployeeName(employee.getFullName());
        Asset a = assets.findById(x.getAssetId()).orElseThrow();
        if (a.getStatus() != AssetStatus.AVAILABLE)
            throw new IllegalStateException("Only available assets can be allocated");
        a.setStatus(AssetStatus.ALLOCATED);
        x.setActive(true);
        var saved = allocations.save(x);
        history.save(new AssetHistory(a.getId(), "ALLOCATED", "Assigned to " + x.getEmployeeName(), "system"));
        events.publish(a.getId(), "ALLOCATED", x.getEmployeeName());
        return saved;
    }

    @Transactional
    public Allocation returnAsset(long id, String condition, String remarks) {
        Allocation x = allocations.findById(id).orElseThrow();
        if (!x.isActive()) throw new IllegalStateException("Allocation is already closed");
        AssetStatus next = switch (condition == null ? "" : condition.toUpperCase(java.util.Locale.ROOT)) {
            case "GOOD" -> AssetStatus.AVAILABLE;
            case "DAMAGED" -> AssetStatus.UNDER_MAINTENANCE;
            case "LOST" -> AssetStatus.LOST;
            default -> throw new IllegalArgumentException("Return condition must be Good, Damaged or Lost");
        };
        Asset a = assets.findById(x.getAssetId()).orElseThrow();
        x.setActive(false);
        x.setActualReturnDate(LocalDate.now());
        x.setReturnCondition(condition);
        x.setRemarks(remarks);
        a.setStatus(next);
        history.save(new AssetHistory(a.getId(), "RETURNED", "Condition: " + condition, "system"));
        events.publish(a.getId(), "RETURNED", condition);
        return x;
    }
}
