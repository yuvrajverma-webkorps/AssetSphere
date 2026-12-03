package com.assetsphere.license;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface LicenseAllocationRepository extends JpaRepository<LicenseAllocation, Long> {

    List<LicenseAllocation> findAllByOrderByAssignedOnDesc();
}
