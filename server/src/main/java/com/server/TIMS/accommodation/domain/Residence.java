package com.server.TIMS.accommodation.domain;

import com.server.TIMS.common.domain.InstitutionScopedEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

@Entity
@Table(name = "residences", uniqueConstraints = @UniqueConstraint(
    name = "uq_residences_tenant_code", columnNames = {"institution_id", "code"}))
public class Residence extends InstitutionScopedEntity {
    @Column(nullable = false, length = 30)
    private String code;
    @Column(nullable = false, length = 150)
    private String name;
    @Column(nullable = false, length = 250)
    private String location;
    @Column(nullable = false)
    private boolean active = true;

    protected Residence() {}

    public Residence(String code, String name, String location) {
        this.code = code;
        this.name = name;
        this.location = location;
    }

    public String getCode() { return code; }
    public String getName() { return name; }
    public String getLocation() { return location; }
    public boolean isActive() { return active; }
    public void update(String name, String location, boolean active) {
        this.name = name;
        this.location = location;
        this.active = active;
    }
}
