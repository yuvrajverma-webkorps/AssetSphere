package com.assetsphere.asset;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface AssetHistoryRepository extends JpaRepository<AssetHistory, Long> {

    List<AssetHistory> findByAssetIdOrderByOccurredAtDesc(Long assetId);
}
