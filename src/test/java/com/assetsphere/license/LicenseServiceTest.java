package com.assetsphere.license;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class LicenseServiceTest {

    @Test
    void preventsSeatOverAllocation() {
        LicenseRepository licenses = mock(LicenseRepository.class);
        LicenseAllocationRepository allocations = mock(LicenseAllocationRepository.class);
        SoftwareLicense l = new SoftwareLicense();
        l.setTotalSeats(1);
        l.setUsedSeats(1);
        when(licenses.findById(9L)).thenReturn(java.util.Optional.of(l));
        LicenseAllocation a = new LicenseAllocation();
        a.setLicenseId(9L);
        assertThrows(IllegalStateException.class, () -> new LicenseService(licenses, allocations).assign(a));
        verify(allocations, never()).save(any());
    }

    @Test
    void assignsAvailableSeatAndIncrementsCounter() {
        LicenseRepository licenses = mock(LicenseRepository.class);
        LicenseAllocationRepository allocations = mock(LicenseAllocationRepository.class);
        SoftwareLicense l = new SoftwareLicense();
        l.setTotalSeats(3);
        l.setUsedSeats(1);
        when(licenses.findById(9L)).thenReturn(java.util.Optional.of(l));
        when(allocations.save(any())).thenAnswer(i -> i.getArgument(0));
        LicenseAllocation a = new LicenseAllocation();
        a.setLicenseId(9L);
        a.setEmployeeId("E-4");
        a.setEmployeeName("Jordan Lee");
        assertNotNull(new LicenseService(licenses, allocations).assign(a));
        assertEquals(2, l.getUsedSeats());
    }
}
