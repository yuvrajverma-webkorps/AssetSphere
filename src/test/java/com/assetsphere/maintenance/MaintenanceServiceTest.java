package com.assetsphere.maintenance;

import com.assetsphere.asset.*;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class MaintenanceServiceTest {

    @Test
    void schedulingAvailableAssetChangesStatusAndWritesHistory() {
        MaintenanceRepository records = mock(MaintenanceRepository.class);
        AssetRepository assets = mock(AssetRepository.class);
        AssetHistoryRepository history = mock(AssetHistoryRepository.class);
        MaintenanceRecord record = new MaintenanceRecord();
        record.setAssetId(17L);
        record.setMaintenanceType("Inspection");
        record.setScheduledDate(LocalDate.now().plusDays(1));
        Asset asset = new Asset();
        asset.setStatus(AssetStatus.AVAILABLE);
        when(assets.findById(17L)).thenReturn(Optional.of(asset));
        when(records.save(any())).thenAnswer(invocation -> invocation.getArgument(0));

        MaintenanceRecord result = new MaintenanceService(records, assets, history).schedule(record);

        assertEquals("SCHEDULED", result.getStatus());
        assertEquals(AssetStatus.UNDER_MAINTENANCE, asset.getStatus());
        verify(history).save(any(AssetHistory.class));
    }

    @Test
    void completingScheduledWorkReturnsAssetToAvailable() {
        MaintenanceRepository records = mock(MaintenanceRepository.class);
        AssetRepository assets = mock(AssetRepository.class);
        AssetHistoryRepository history = mock(AssetHistoryRepository.class);
        MaintenanceRecord record = new MaintenanceRecord();
        record.setAssetId(17L);
        record.setMaintenanceType("Repair");
        record.setDescription("Replace power supply");
        record.setStatus("SCHEDULED");
        Asset asset = new Asset();
        asset.setStatus(AssetStatus.UNDER_MAINTENANCE);
        when(records.findById(4L)).thenReturn(Optional.of(record));
        when(assets.findById(17L)).thenReturn(Optional.of(asset));

        MaintenanceRecord result = new MaintenanceService(records, assets, history).complete(4L);

        assertEquals("COMPLETED", result.getStatus());
        assertNotNull(result.getCompletedDate());
        assertEquals(AssetStatus.AVAILABLE, asset.getStatus());
        verify(history).save(any(AssetHistory.class));
    }

    @Test
    void cancellingScheduledWorkReturnsAssetToAvailable() {
        MaintenanceRepository records = mock(MaintenanceRepository.class);
        AssetRepository assets = mock(AssetRepository.class);
        AssetHistoryRepository history = mock(AssetHistoryRepository.class);
        MaintenanceRecord record = new MaintenanceRecord();
        record.setAssetId(17L);
        record.setMaintenanceType("Inspection");
        record.setStatus("SCHEDULED");
        Asset asset = new Asset();
        asset.setStatus(AssetStatus.UNDER_MAINTENANCE);
        when(records.findById(4L)).thenReturn(Optional.of(record));
        when(assets.findById(17L)).thenReturn(Optional.of(asset));

        MaintenanceRecord result = new MaintenanceService(records, assets, history).cancel(4L);

        assertEquals("CANCELLED", result.getStatus());
        assertEquals(AssetStatus.AVAILABLE, asset.getStatus());
        verify(history).save(any(AssetHistory.class));
    }

    @Test
    void cancelledWorkCannotBeCompleted() {
        MaintenanceRepository records = mock(MaintenanceRepository.class);
        MaintenanceRecord record = new MaintenanceRecord();
        record.setStatus("CANCELLED");
        when(records.findById(4L)).thenReturn(Optional.of(record));
        MaintenanceService service = new MaintenanceService(records,
            mock(AssetRepository.class),
            mock(AssetHistoryRepository.class));
        assertThrows(IllegalStateException.class, () -> service.complete(4L));
    }
}
