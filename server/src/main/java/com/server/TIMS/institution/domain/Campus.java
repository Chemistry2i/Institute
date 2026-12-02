package com.server.TIMS.institution.domain;

import com.server.TIMS.common.domain.InstitutionScopedEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

@Entity
@Table(name = "campuses", uniqueConstraints = @UniqueConstraint(
    name = "uq_campuses_institution_code", columnNames = {"institution_id", "code"}))
public class Campus extends InstitutionScopedEntity {
    @Column(nullable = false, length = 24)
    private String code;
    @Column(nullable = false, length = 150)
    private String name;
    @Column(length = 200)
    private String location;
    @Column(nullable = false)
    private boolean active = true;

    protected Campus() {}

    public Campus(String code, String name, String location) {
        this.code = code;
        this.name = name;
        this.location = location;
    }

    public String getCode() { return code; }
    public String getName() { return name; }
    public String getLocation() { return location; }
    public boolean isActive() { return active; }
    public void update(String name, String location) { this.name = name; this.location = location; }
    public void setActive(boolean active) { this.active = active; }
}
