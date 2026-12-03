package com.assetsphere.license;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;

@Service
public class LicenseService {

    private final LicenseRepository licenses;

    private final LicenseAllocationRepository allocations;

    public LicenseService(LicenseRepository l, LicenseAllocationRepository a) {
        licenses = l;
        allocations = a;
    }

    public SoftwareLicense save(SoftwareLicense license) {
        if (license.getId() == null) license.setUsedSeats(0);
        if (license.getTotalSeats() < 1 || license.getUsedSeats() < 0 || license.getUsedSeats() > license.getTotalSeats())
            throw new IllegalArgumentException("License seat counts are invalid");
        return licenses.save(license);
    }

    @Transactional
    public LicenseAllocation assign(LicenseAllocation x) {
        SoftwareLicense l = licenses.findById(x.getLicenseId()).orElseThrow();
        if (l.getExpiryDate() != null && l.getExpiryDate().isBefore(LocalDate.now()))
            throw new IllegalStateException("Expired licenses cannot be assigned");
        if (l.getUsedSeats() >= l.getTotalSeats()) throw new IllegalStateException("No license seats available");
        l.setUsedSeats(l.getUsedSeats() + 1);
        return allocations.save(x);
    }

    @Transactional
    public LicenseAllocation release(long id) {
        LicenseAllocation a = allocations.findById(id).orElseThrow();
        if (a.getReleasedOn() != null) throw new IllegalStateException("License assignment already released");
        a.setReleasedOn(LocalDate.now());
        SoftwareLicense l = licenses.findById(a.getLicenseId()).orElseThrow();
        l.setUsedSeats(Math.max(0, l.getUsedSeats() - 1));
        return a;
    }
}
