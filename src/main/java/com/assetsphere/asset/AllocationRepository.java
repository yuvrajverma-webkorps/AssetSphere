package com.assetsphere.asset;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface AllocationRepository extends JpaRepository<Allocation, Long> {

    boolean existsByAssetIdAndActiveTrue(Long assetId);

    List<Allocation> findAllByOrderByAllocationDateDesc();

    List<Allocation> findByEmployeeIdOrderByAllocationDateDesc(String employeeId);

    List<Allocation> findByEmployeeIdAndActiveTrueOrderByAllocationDateDesc(String employeeId);

    List<Allocation> findByAssetIdAndEmployeeId(Long assetId, String employeeId);
}
