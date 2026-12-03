package com.assetsphere.asset;

import jakarta.persistence.*;

import java.time.Instant;

@Entity
@Table(name = "asset_history")
public class AssetHistory {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private Long assetId;
    @Column(length = 80)
    private String action;
    @Column(length = 1000)
    private String details;
    @Column(length = 255)
    private String actor;
    @Column(nullable = false)
    private Instant occurredAt = Instant.now();

    protected AssetHistory() {
    }

    public AssetHistory(Long id, String action, String details, String actor) {
        this.assetId = id;
        this.action = action;
        this.details = details;
        this.actor = actor;
    }

    public Long getId() {
        return id;
    }

    public Long getAssetId() {
        return assetId;
    }

    public String getAction() {
        return action;
    }

    public String getDetails() {
        return details;
    }

    public String getActor() {
        return actor;
    }

    public Instant getOccurredAt() {
        return occurredAt;
    }
}
