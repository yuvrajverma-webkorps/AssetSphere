package com.assetsphere.audit;

import jakarta.persistence.*;

import java.time.Instant;

@Entity
@Table(name = "audit_logs")
public class AuditLog {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    Long id;
    @Column(length = 255)
    String username;
    @Column(length = 255)
    String action;
    @Column(length = 100)
    String entityType;
    @Column(length = 100)
    String entityId;
    @Column(nullable = false)
    Instant createdAt = Instant.now();

    protected AuditLog() {
    }

    public AuditLog(String user, String action, String type, String id) {
        username = user;
        this.action = action;
        entityType = type;
        entityId = id;
    }

    public Long getId() {
        return id;
    }

    public String getUsername() {
        return username;
    }

    public String getAction() {
        return action;
    }

    public String getEntityType() {
        return entityType;
    }

    public String getEntityId() {
        return entityId;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
