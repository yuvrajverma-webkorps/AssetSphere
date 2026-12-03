package com.assetsphere.maintenance;

import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;

public interface MaintenanceRepository extends JpaRepository<MaintenanceRecord, Long> {

    List<MaintenanceRecord> findByScheduledDateBetweenAndStatus(LocalDate from, LocalDate to, String status);
}
