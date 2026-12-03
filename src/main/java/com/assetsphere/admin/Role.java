package com.assetsphere.admin;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;

import java.util.HashSet;
import java.util.Set;

@Entity
@Table(name = "roles")
public class Role {

    @Id
    @NotBlank
    @Column(length = 80)
    String name;
    @Column(length = 255)
    String description;
    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "role_permissions", joinColumns = @JoinColumn(name = "role_name"))
    @Column(name = "permission_name", nullable = false, length = 100)
    Set<String> permissions = new HashSet<>();

    protected Role() {
    }

    public Role(String n, String d) {
        name = n;
        description = d;
    }

    public String getName() {
        return name;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String d) {
        description = d;
    }

    public Set<String> getPermissions() {
        return permissions;
    }

    public void setPermissions(Set<String> p) {
        permissions = new HashSet<>(p);
    }
}
