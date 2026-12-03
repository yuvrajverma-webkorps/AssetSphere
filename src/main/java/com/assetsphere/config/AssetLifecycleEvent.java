package com.assetsphere.config;

import java.time.Instant;

public record AssetLifecycleEvent(Long assetId, String event, String details, Instant occurredAt) {

    public AssetLifecycleEvent(Long assetId, String event, String details) {
        this(assetId, event, details, Instant.now());
    }
}
