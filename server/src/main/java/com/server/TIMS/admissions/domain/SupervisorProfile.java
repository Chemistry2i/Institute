package com.server.TIMS.admissions.domain;

import com.server.TIMS.common.domain.InstitutionScopedEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
import jakarta.persistence.Table;
import java.util.UUID;

@Entity
@Table(name = "supervisor_profiles")
public class SupervisorProfile extends InstitutionScopedEntity {
    @Column(name = "staff_id", length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID staffId;
    @Column(name = "name", nullable = false, length = 200)
    private String name;
    @Column(name = "research_interests", length = 2000)
    private String researchInterests;
    @Column(name = "max_students", nullable = false)
    private int maxStudents = 5;

    protected SupervisorProfile() {}

    public SupervisorProfile(String name) { this.name = name; }

    public UUID getStaffId() { return staffId; }
    public void setStaffId(UUID staffId) { this.staffId = staffId; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getResearchInterests() { return researchInterests; }
    public void setResearchInterests(String researchInterests) { this.researchInterests = researchInterests; }
    public int getMaxStudents() { return maxStudents; }
    public void setMaxStudents(int maxStudents) { this.maxStudents = maxStudents; }
}
