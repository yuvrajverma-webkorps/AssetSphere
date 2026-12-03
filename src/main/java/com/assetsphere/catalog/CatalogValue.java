package com.assetsphere.catalog;

import jakarta.persistence.*;

@Entity
@Table(name = "catalog_values", uniqueConstraints = @UniqueConstraint(columnNames = {"catalog_type", "name"}), indexes = @Index(name = "idx_catalog_type_active", columnList = "catalog_type,active"))
public class CatalogValue {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(name = "catalog_type", nullable = false, length = 40)
    private String type;
    @Column(nullable = false, length = 160)
    private String name;
    @Column(length = 500)
    private String description;
    @Column(nullable = false)
    private boolean active = true;

    protected CatalogValue() {
    }

    public CatalogValue(String type, String name, String description) {
        this.type = type;
        this.name = name;
        this.description = description;
    }

    public Long getId() {
        return id;
    }

    public String getType() {
        return type;
    }

    public String getName() {
        return name;
    }

    public void setName(String x) {
        name = x;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String x) {
        description = x;
    }

    public boolean isActive() {
        return active;
    }

    public void setActive(boolean x) {
        active = x;
    }
}
