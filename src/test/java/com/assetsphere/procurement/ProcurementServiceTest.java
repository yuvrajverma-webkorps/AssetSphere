package com.assetsphere.procurement;

import com.assetsphere.asset.Asset;
import com.assetsphere.asset.AssetHistory;
import com.assetsphere.asset.AssetHistoryRepository;
import com.assetsphere.asset.AssetRepository;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.*;

class ProcurementServiceTest {

    @Test
    void approvalGeneratesPurchaseOrder() {
        PurchaseRequestRepository requests = mock(PurchaseRequestRepository.class);
        PurchaseOrderRepository orders = mock(PurchaseOrderRepository.class);
        PurchaseRequest p = new PurchaseRequest();
        p.id = 12L;
        p.setStatus("PENDING");
        p.setVendor("Acme");
        when(requests.findById(12L)).thenReturn(java.util.Optional.of(p));
        when(orders.save(any())).thenAnswer(i -> i.getArgument(0));
        var saved = new ProcurementService(requests,
            orders,
            mock(AssetRepository.class),
            mock(AssetHistoryRepository.class)).decide(12L, true, "finance-user");
        assertEquals("APPROVED", saved.getStatus());
        verify(orders).save(argThat(o -> "PO-00000012".equals(o.getOrderNumber())));
    }

    @Test
    void receiptCreatesAssetsAndClosesOrder() {
        PurchaseRequestRepository requests = mock(PurchaseRequestRepository.class);
        PurchaseOrderRepository orders = mock(PurchaseOrderRepository.class);
        AssetRepository assets = mock(AssetRepository.class);
        AssetHistoryRepository history = mock(AssetHistoryRepository.class);
        PurchaseRequest p = new PurchaseRequest();
        p.id = 5L;
        p.setStatus("APPROVED");
        p.setDescription("Laptops");
        p.setVendor("Acme");
        p.setQuantity(2);
        p.setEstimatedCost(new BigDecimal("2000.00"));
        when(requests.findById(5L)).thenReturn(java.util.Optional.of(p));
        when(orders.findByRequestId(5L)).thenReturn(java.util.Optional.of(new PurchaseOrder(5L,
            "PO-00000005",
            "Acme")));
        when(assets.save(any())).thenAnswer(i -> i.getArgument(0));
        assertEquals(2, new ProcurementService(requests, orders, assets, history).receive(5L, "Laptop", "HQ"));
        verify(assets, times(2)).save(any(Asset.class));
        verify(history, times(2)).save(any(AssetHistory.class));
    }
}
