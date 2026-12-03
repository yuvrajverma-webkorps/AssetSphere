package com.assetsphere.catalog;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface CatalogValueRepository extends JpaRepository<CatalogValue, Long> {

    List<CatalogValue> findByTypeAndActiveTrueOrderByName(String type);
}
