package com.assetsphere.asset;

import com.assetsphere.audit.Audited;
import com.assetsphere.config.AssetEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;

@Service
public class AssetService {

    private final AssetRepository repo;

    private final AssetEventPublisher events;

    private final AssetHistoryRepository history;

    public AssetService(AssetRepository repo, AssetEventPublisher events, AssetHistoryRepository history) {
        this.repo = repo;
        this.events = events;
        this.history = history;
    }

    public org.springframework.data.domain.Page<Asset> search(String q,
                                                              AssetStatus s,
                                                              org.springframework.data.domain.Pageable p) {
        return repo.search(q == null || q.isBlank() ? null : q, s, p);
    }

    public Optional<Asset> find(long id) {
        return repo.findById(id);
    }

    @Audited(action = "SAVE", entity = "Asset")
    @Transactional
    public Asset save(Asset a) {
        boolean created = a.getId() == null;
        if (a.getPurchasePrice() == null || a.getPurchasePrice().signum() < 0)
            throw new IllegalArgumentException("Purchase price must be zero or greater");
        if (a.getUsefulLifeYears() < 1) throw new IllegalArgumentException("Useful life must be at least one year");
        if (a.getResidualValue() == null) a.setResidualValue(java.math.BigDecimal.ZERO);
        if (a.getResidualValue().signum() < 0 || a.getResidualValue().compareTo(a.getPurchasePrice()) > 0)
            throw new IllegalArgumentException("Residual value must be between zero and purchase cost");
        if (created) a.setStatus(AssetStatus.AVAILABLE);
        else {
            Asset persisted = repo.findById(a.getId()).orElseThrow();
            if (a.getStatus() != persisted.getStatus())
                throw new IllegalStateException("Use an approved lifecycle action to change asset status");
        }
        Asset saved = repo.save(a);
        history.save(new AssetHistory(saved.getId(), created ? "CREATED" : "UPDATED", saved.getAssetTag(), "system"));
        events.publish(saved.getId(), created ? "ASSET_CREATED" : "ASSET_UPDATED", saved.getAssetTag());
        return saved;
    }

    @Transactional
    public Asset configureDepreciation(long id, int usefulLifeYears, java.math.BigDecimal residualValue) {
        Asset a = repo.findById(id).orElseThrow();
        if (usefulLifeYears < 1 || residualValue == null || residualValue.signum() < 0 || residualValue.compareTo(a.getPurchasePrice()) > 0)
            throw new IllegalArgumentException(
                "Useful life must be positive and residual value between zero and purchase cost");
        a.setUsefulLifeYears(usefulLifeYears);
        a.setResidualValue(residualValue);
        return a;
    }

    @Audited(action = "STATUS_CHANGE", entity = "Asset")
    @Transactional
    public Asset transition(long id, AssetStatus next) {
        Asset a = repo.findById(id).orElseThrow();
        AssetStatus old = a.getStatus();
        boolean valid = switch (old) {
            case AVAILABLE ->
                next == AssetStatus.ALLOCATED || next == AssetStatus.UNDER_MAINTENANCE || next == AssetStatus.RETIRED || next == AssetStatus.DAMAGED || next == AssetStatus.LOST;
            case ALLOCATED ->
                next == AssetStatus.AVAILABLE || next == AssetStatus.UNDER_MAINTENANCE || next == AssetStatus.DAMAGED || next == AssetStatus.LOST;
            case UNDER_MAINTENANCE ->
                next == AssetStatus.AVAILABLE || next == AssetStatus.DAMAGED || next == AssetStatus.RETIRED;
            case RETIRED -> next == AssetStatus.DISPOSED;
            default -> false;
        };
        if (!valid) throw new IllegalStateException("Invalid asset status transition: " + old + " → " + next);
        a.setStatus(next);
        history.save(new AssetHistory(a.getId(), "STATUS_CHANGED", old + "->" + next, "system"));
        events.publish(a.getId(), "STATUS_CHANGED", old + "->" + next);
        return a;
    }

    public Map<String, Long> summary() {
        var m = new LinkedHashMap<String, Long>();
        m.put("total", repo.count());
        for (var s : AssetStatus.values()) m.put(s.name().toLowerCase(), repo.countByStatus(s));
        return m;
    }
}
