package com.assetsphere.maintenance;

import com.assetsphere.asset.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;

@Service
public class MaintenanceService {

    private final MaintenanceRepository records;

    private final AssetRepository assets;

    private final AssetHistoryRepository history;

    public MaintenanceService(MaintenanceRepository r, AssetRepository a, AssetHistoryRepository h) {
        records = r;
        assets = a;
        history = h;
    }

    @Transactional
    public MaintenanceRecord schedule(MaintenanceRecord r) {
        Asset a = assets.findById(r.getAssetId()).orElseThrow();
        if (a.getStatus() != AssetStatus.AVAILABLE && a.getStatus() != AssetStatus.DAMAGED)
            throw new IllegalStateException("Only available or damaged assets can be scheduled for maintenance");
        a.setStatus(AssetStatus.UNDER_MAINTENANCE);
        r.setStatus("SCHEDULED");
        history.save(new AssetHistory(a.getId(), "MAINTENANCE_SCHEDULED", r.getMaintenanceType(), "system"));
        return records.save(r);
    }

    @Transactional
    public MaintenanceRecord complete(long id) {
        MaintenanceRecord r = records.findById(id).orElseThrow();
        if (!"SCHEDULED".equals(r.getStatus()))
            throw new IllegalStateException("Only scheduled maintenance can be completed");
        r.setStatus("COMPLETED");
        r.setCompletedDate(LocalDate.now());
        Asset a = assets.findById(r.getAssetId()).orElseThrow();
        a.setStatus(AssetStatus.AVAILABLE);
        history.save(new AssetHistory(a.getId(), "MAINTENANCE_COMPLETED", r.getDescription(), "system"));
        return r;
    }

    @Transactional
    public MaintenanceRecord cancel(long id) {
        MaintenanceRecord record = records.findById(id).orElseThrow();
        if (!"SCHEDULED".equals(record.getStatus()))
            throw new IllegalStateException("Only scheduled maintenance can be cancelled");
        record.setStatus("CANCELLED");
        Asset asset = assets.findById(record.getAssetId()).orElseThrow();
        if (asset.getStatus() == AssetStatus.UNDER_MAINTENANCE) asset.setStatus(AssetStatus.AVAILABLE);
        history.save(new AssetHistory(asset.getId(), "MAINTENANCE_CANCELLED", record.getMaintenanceType(), "system"));
        return record;
    }
}
