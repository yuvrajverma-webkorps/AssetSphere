package com.assetsphere.asset;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class AssetServiceTest {

    @Test
    void rejectsInvalidLifecycleTransition() {
        AssetRepository repo = mock(AssetRepository.class);
        Asset asset = new Asset();
        asset.setAssetTag("A1");
        asset.setName("Laptop");
        asset.setCategory("Laptop");
        asset.setStatus(AssetStatus.DISPOSED);
        when(repo.findById(1L)).thenReturn(java.util.Optional.of(asset));
        AssetService service = new AssetService(repo,
            mock(com.assetsphere.config.AssetEventPublisher.class),
            mock(AssetHistoryRepository.class));
        assertThrows(IllegalStateException.class, () -> service.transition(1, AssetStatus.AVAILABLE));
    }

    @Test
    void availableAssetCanBeAllocated() {
        AssetRepository repo = mock(AssetRepository.class);
        Asset a = new Asset();
        a.setStatus(AssetStatus.AVAILABLE);
        when(repo.findById(1L)).thenReturn(java.util.Optional.of(a));
        AssetService service = new AssetService(repo,
            mock(com.assetsphere.config.AssetEventPublisher.class),
            mock(AssetHistoryRepository.class));
        assertEquals(AssetStatus.ALLOCATED, service.transition(1, AssetStatus.ALLOCATED).getStatus());
    }
}
