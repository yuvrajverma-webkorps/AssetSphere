package com.assetsphere.notifications;

import jakarta.persistence.*;

import java.time.Instant;

@Entity
@Table(name = "notifications")
public class Notification {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    Long id;

    String recipient;
    @Column(nullable = false, length = 1000)
    String message;

    boolean readFlag;

    String dedupKey;
    @Column(nullable = false)
    Instant createdAt = Instant.now();

    public Long getId() {
        return id;
    }

    public String getRecipient() {
        return recipient;
    }

    public String getMessage() {
        return message;
    }

    public boolean isReadFlag() {
        return readFlag;
    }

    public void setReadFlag(boolean v) {
        readFlag = v;
    }

    public String getDedupKey() {
        return dedupKey;
    }

    public void setDedupKey(String v) {
        dedupKey = v;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
