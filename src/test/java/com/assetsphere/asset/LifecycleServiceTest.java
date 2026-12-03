package com.assetsphere.asset;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class LifecycleServiceTest {

    @Test
    void allocationChangesAssetStatusAndRecordsHistory() {
        AssetRepository assets = mock(AssetRepository.class);
        AllocationRepository allocations = mock(AllocationRepository.class);
        AssetHistoryRepository history = mock(AssetHistoryRepository.class);
        var employees = mock(com.assetsphere.admin.EmployeeRepository.class);
        var employee = new com.assetsphere.admin.Employee();
        employee.setEmployeeNumber("E1");
        employee.setFullName("Alex Employee");
        when(employees.findByEmployeeNumber("E1")).thenReturn(java.util.Optional.of(employee));
        Asset a = new Asset();
        a.setStatus(AssetStatus.AVAILABLE);
        when(assets.findById(7L)).thenReturn(java.util.Optional.of(a));
        when(allocations.save(any())).thenAnswer(i -> i.getArgument(0));
        Allocation x = new Allocation();
        x.setAssetId(7L);
        x.setEmployeeId("E1");
        x.setEmployeeName("spoofed");
        LifecycleService service = new LifecycleService(assets,
            allocations,
            history,
            mock(com.assetsphere.config.AssetEventPublisher.class),
            employees);
        assertTrue(service.allocate(x).isActive());
        assertEquals("Alex Employee", x.getEmployeeName());
        assertEquals(AssetStatus.ALLOCATED, a.getStatus());
        verify(history).save(any(AssetHistory.class));
    }

    @Test
    void preventsAllocationOfUnavailableAsset() {
        AssetRepository assets = mock(AssetRepository.class);
        AllocationRepository allocations = mock(AllocationRepository.class);
        AssetHistoryRepository history = mock(AssetHistoryRepository.class);
        var employees = mock(com.assetsphere.admin.EmployeeRepository.class);
        var employee = new com.assetsphere.admin.Employee();
        employee.setEmployeeNumber("E1");
        when(employees.findByEmployeeNumber("E1")).thenReturn(java.util.Optional.of(employee));
        Asset a = new Asset();
        a.setStatus(AssetStatus.RETIRED);
        when(assets.findById(3L)).thenReturn(java.util.Optional.of(a));
        Allocation x = new Allocation();
        x.setAssetId(3L);
        x.setEmployeeId("E1");
        assertThrows(IllegalStateException.class,
            () -> new LifecycleService(assets,
                allocations,
                history,
                mock(com.assetsphere.config.AssetEventPublisher.class),
                employees).allocate(x));
        verify(allocations, never()).save(any());
    }
}
