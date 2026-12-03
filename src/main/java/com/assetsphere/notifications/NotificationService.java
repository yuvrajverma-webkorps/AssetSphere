package com.assetsphere.notifications;

import com.assetsphere.asset.AssetRepository;
import com.assetsphere.license.LicenseRepository;
import com.assetsphere.maintenance.MaintenanceRepository;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;

@Service
public class NotificationService {

    private final NotificationRepository notes;

    private final AssetRepository assets;

    private final LicenseRepository licenses;

    private final MaintenanceRepository maintenance;

    public NotificationService(NotificationRepository notes, AssetRepository assets,
                               LicenseRepository licenses, MaintenanceRepository maintenance) {
        this.notes = notes;
        this.assets = assets;
        this.licenses = licenses;
        this.maintenance = maintenance;
    }

    @Transactional
    @Scheduled(cron = "0 0 8 * * *", zone = "${assetsphere.timezone:America/New_York}")
    public void checkExpiries() {
        LocalDate today = LocalDate.now(), warrantyLimit = today.plusDays(30);
        assets.findAll().stream().filter(a -> within(a.getWarrantyEnd(), today, warrantyLimit))
            .forEach(a -> notifyOnce("warranty:" + a.getId() + ":" + a.getWarrantyEnd(),
                "Warranty expires for " + a.getAssetTag() + " on " + a.getWarrantyEnd()));
        assets.findAll().stream().filter(a -> within(a.getAmcEnd(), today, warrantyLimit))
            .forEach(a -> notifyOnce("amc:" + a.getId() + ":" + a.getAmcEnd(),
                "AMC expires for " + a.getAssetTag() + " on " + a.getAmcEnd()));
        licenses.findAll().stream().filter(l -> within(l.getExpiryDate(), today, warrantyLimit))
            .forEach(l -> notifyOnce("license:" + l.getId() + ":" + l.getExpiryDate(),
                "License expires: " + l.getSoftwareName() + " on " + l.getExpiryDate()));
        maintenance.findByScheduledDateBetweenAndStatus(today, today.plusDays(7), "SCHEDULED")
            .forEach(r -> notifyOnce("maintenance:" + r.getId() + ":" + r.getScheduledDate(),
                "Upcoming maintenance for asset " + r.getAssetId() + " on " + r.getScheduledDate()));
    }

    private boolean within(LocalDate date, LocalDate start, LocalDate end) {
        return date != null && !date.isBefore(start) && !date.isAfter(end);
    }

    private void notifyOnce(String key, String message) {
        if (!notes.existsByDedupKey(key)) {
            Notification n = new Notification();
            n.dedupKey = key;
            n.recipient = "IT_ADMIN";
            n.message = message;
            notes.save(n);
        }
    }

    public List<Notification> all() {
        return notes.findAll();
    }

    @Transactional
    public void markRead(long id) {
        Notification n = notes.findById(id).orElseThrow();
        n.setReadFlag(true);
    }
}
