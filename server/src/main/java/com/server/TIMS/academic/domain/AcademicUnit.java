package com.server.TIMS.academic.domain;

import com.server.TIMS.common.domain.InstitutionScopedEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.util.UUID;

@Entity
@Table(name = "academic_units", uniqueConstraints = {
    @UniqueConstraint(name = "uq_academic_units_institution_id", columnNames = {"institution_id", "id"}),
    @UniqueConstraint(name = "uq_academic_units_institution_type_code", columnNames = {"institution_id", "unit_type", "code"})
})
public class AcademicUnit extends InstitutionScopedEntity {
    @Enumerated(EnumType.STRING)
    @Column(name = "unit_type", nullable = false, length = 20)
    private AcademicUnitType type;

    @Column(nullable = false, length = 24)
    private String code;

    @Column(nullable = false, length = 120)
    private String name;

    @Column(name = "parent_unit_id", length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID parentUnitId;

    @Column(nullable = false)
    private boolean active = true;

    protected AcademicUnit() {
    }

    public AcademicUnit(AcademicUnitType type, String code, String name, UUID parentUnitId) {
        this.type = type;
        this.code = code;
        this.name = name;
        this.parentUnitId = parentUnitId;
    }

    public AcademicUnitType getType() { return type; }
    public String getCode() { return code; }
    public String getName() { return name; }
    public UUID getParentUnitId() { return parentUnitId; }
    @Column(name = "campus_id", length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID campusId;
    public UUID getCampusId() { return campusId; }
    public void assignCampus(UUID campusId) { this.campusId = campusId; }
    public boolean isActive() { return active; }

    public void update(String name, UUID parentUnitId) {
        this.name = name;
        this.parentUnitId = parentUnitId;
    }

    public void changeActive(boolean active) {
        this.active = active;
    }
}
