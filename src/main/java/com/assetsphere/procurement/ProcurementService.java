package com.assetsphere.procurement;

import com.assetsphere.asset.Asset;
import com.assetsphere.asset.AssetHistory;
import com.assetsphere.asset.AssetHistoryRepository;
import com.assetsphere.asset.AssetRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;

@Service
public class ProcurementService {

    private final PurchaseRequestRepository requests;

    private final PurchaseOrderRepository orders;

    private final AssetRepository assets;

    private final AssetHistoryRepository history;

    public ProcurementService(PurchaseRequestRepository r,
                              PurchaseOrderRepository o,
                              AssetRepository a,
                              AssetHistoryRepository h) {
        requests = r;
        orders = o;
        assets = a;
        history = h;
    }

    @Transactional
    public PurchaseRequest submit(PurchaseRequest request) {
        request.setStatus("PENDING");
        return requests.save(request);
    }

    @Transactional
    public PurchaseRequest decide(long id, boolean approve, String approver) {
        var p = requests.findById(id).orElseThrow();
        if (!"PENDING".equals(p.getStatus())) throw new IllegalStateException("Request is not pending");
        p.setStatus(approve ? "APPROVED" : "REJECTED");
        p.setApprovedBy(approver);
        p.approvedAt = Instant.now();
        if (approve) orders.save(new PurchaseOrder(p.getId(), String.format("PO-%08d", p.getId()), p.getVendor()));
        return p;
    }

    @Transactional
    public int receive(long id, String category, String location) {
        var p = requests.findById(id).orElseThrow();
        if (!"APPROVED".equals(p.getStatus()))
            throw new IllegalStateException("Only approved requests can be received");
        BigDecimal each = p.getEstimatedCost() == null ? BigDecimal.ZERO : p.getEstimatedCost().divide(BigDecimal.valueOf(
            p.getQuantity()), 2, java.math.RoundingMode.HALF_UP);
        for (int i = 1; i <= p.getQuantity(); i++) {
            Asset a = new Asset();
            a.setAssetTag("PR" + p.getId() + "-" + i);
            a.setName(p.getDescription() + " " + i);
            a.setCategory(category);
            a.setVendor(p.getVendor());
            a.setLocation(location);
            a.setPurchaseDate(java.time.LocalDate.now());
            a.setPurchasePrice(each);
            Asset received = assets.save(a);
            history.save(new AssetHistory(received.getId(),
                "PURCHASE_RECEIVED",
                "Purchase order for request " + p.getId(),
                p.getApprovedBy()));
        }
        p.setStatus("RECEIVED");
        PurchaseOrder po = orders.findByRequestId(p.getId()).orElseThrow();
        po.status = "RECEIVED";
        po.receivedAt = Instant.now();
        return p.getQuantity();
    }
}
