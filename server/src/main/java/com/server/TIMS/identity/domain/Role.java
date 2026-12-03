package com.server.TIMS.identity.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.JoinTable;
import jakarta.persistence.ManyToMany;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

@Entity
@Table(name = "roles")
public class Role {
    @Id
    @Column(nullable = false, length = 50)
    private String name;

    @Column(nullable = false, length = 150)
    private String description;

    @Column(name = "display_name", nullable = false, length = 50)
    private String displayName;

    @Column(name = "institution_id", length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID institutionId;

    @ManyToMany(fetch = FetchType.EAGER)
    @JoinTable(name = "role_permissions",
        joinColumns = @JoinColumn(name = "role_name"),
        inverseJoinColumns = @JoinColumn(name = "permission_code"))
    private Set<Permission> permissions = new HashSet<>();

    protected Role() {
    }

    public Role(String name, String description) {
        this.name = name;
        this.description = description;
        this.displayName = name.replace('_', ' ');
    }

    public Role(String name, String displayName, String description, UUID institutionId) {
        this.name = name;
        this.displayName = displayName;
        this.description = description;
        this.institutionId = institutionId;
    }

    public String getName() { return name; }
    public String getDescription() { return description; }
    public String getDisplayName() { return displayName; }
    public UUID getInstitutionId() { return institutionId; }
    public Set<Permission> getPermissions() { return permissions; }
    public void updateDescription(String description) { this.description = description; }
    public void updateDetails(String displayName, String description) {
        this.displayName = displayName;
        this.description = description;
    }
    public void replacePermissions(Set<Permission> permissions) {
        this.permissions.clear();
        this.permissions.addAll(permissions);
    }
}
