package com.assetsphere.config;

import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Component;

/**
 * Publishes compact lifecycle events for downstream integrations without coupling the web request to consumers.
 */
@Component
public class AssetEventPublisher {

    private final ApplicationEventPublisher applicationEvents;

    public AssetEventPublisher(ApplicationEventPublisher applicationEvents) {
        this.applicationEvents = applicationEvents;
    }

    public void publish(Long assetId, String event, String details) {
        applicationEvents.publishEvent(new AssetLifecycleEvent(assetId, event, details));
    }
}
