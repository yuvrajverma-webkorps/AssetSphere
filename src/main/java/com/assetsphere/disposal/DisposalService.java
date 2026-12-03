package com.assetsphere.disposal;

import com.assetsphere.asset.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class DisposalService {

    private final DisposalRepository disposals;

    private final AssetRepository assets;

    private final AssetHistoryRepository history;

    public DisposalService(DisposalRepository d, AssetRepository a, AssetHistoryRepository h) {
        disposals = d;
        assets = a;
        history = h;
    }

    @Transactional
    public AssetDisposal request(AssetDisposal d) {
        Asset a = assets.findById(d.getAssetId()).orElseThrow();
        if (a.getStatus() != AssetStatus.RETIRED)
            throw new IllegalStateException("Only retired assets may enter disposal approval");
        d.status = "PENDING";
        return disposals.save(d);
    }

    @Transactional
    public AssetDisposal decide(long id, boolean approve, String actor) {
        AssetDisposal d = disposals.findById(id).orElseThrow();
        if (!"PENDING".equals(d.status)) throw new IllegalStateException("Disposal has already been reviewed");
        d.status = approve ? "APPROVED" : "REJECTED";
        d.approvedBy = actor;
        if (approve) {
            assets.getReferenceById(d.assetId).setStatus(AssetStatus.DISPOSED);
            history.save(new AssetHistory(d.assetId, "DISPOSED", d.reason, actor));
        }
        return d;
    }
}
