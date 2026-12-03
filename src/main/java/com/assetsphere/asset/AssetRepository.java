package com.assetsphere.asset;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface AssetRepository extends JpaRepository<Asset, Long> {

    @Query("select a from Asset a where (:q is null or lower(a.name) like lower(concat('%',:q,'%')) or lower(a.assetTag) like lower(concat('%',:q,'%'))) and (:status is null or a.status=:status)")
    Page<Asset> search(@Param("q") String q, @Param("status") AssetStatus status, Pageable page);

    long countByStatus(AssetStatus status);
}
