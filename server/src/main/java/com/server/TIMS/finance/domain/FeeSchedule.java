package com.server.TIMS.finance.domain;

import com.server.TIMS.common.domain.InstitutionScopedEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
import java.util.UUID;

@Entity
@Table(name = "fee_schedules", uniqueConstraints = @UniqueConstraint(
    name = "uq_fee_schedules_code", columnNames = {"institution_id", "code"}))
public class FeeSchedule extends InstitutionScopedEntity {
    @Column(nullable = false, length = 30) private String code;
    @Column(nullable = false, length = 150) private String name;
    @Column(name = "academic_period_id", nullable = false, length = 36) @JdbcTypeCode(SqlTypes.CHAR) private UUID academicPeriodId;
    @Column(name = "programme_id", length = 36) @JdbcTypeCode(SqlTypes.CHAR) private UUID programmeId;
    @Column(name = "faculty_id", length = 36) @JdbcTypeCode(SqlTypes.CHAR) private UUID facultyId;
    @Column(name = "department_id", length = 36) @JdbcTypeCode(SqlTypes.CHAR) private UUID departmentId;
    @Column(name = "programme_version_id", length = 36) @JdbcTypeCode(SqlTypes.CHAR) private UUID programmeVersionId;
    @Column(name = "academic_year_id", length = 36) @JdbcTypeCode(SqlTypes.CHAR) private UUID academicYearId;
    @Column(name = "semester_id", length = 36) @JdbcTypeCode(SqlTypes.CHAR) private UUID semesterId;
    @Column(name = "year_of_study") private Integer yearOfStudy;
    @Column(name = "study_mode", length = 40) private String studyMode;
    @Column(name = "student_category", length = 40) private String studentCategory;
    @Column(name = "campus_id", length = 36) @JdbcTypeCode(SqlTypes.CHAR) private UUID campusId;
    @Column(name = "admission_category", length = 40) private String admissionCategory;
    @Column(nullable = false, length = 3) private String currency;
    @Column(nullable = false) private boolean active = true;
    protected FeeSchedule() {}
    public FeeSchedule(String code, String name, UUID academicPeriodId, UUID programmeId, String currency) {
        this.code=code; this.name=name; this.academicPeriodId=academicPeriodId; this.programmeId=programmeId; this.currency=currency;
    }
    public String getCode(){return code;}
    public String getName(){return name;}
    public UUID getAcademicPeriodId(){return academicPeriodId;}
    public UUID getProgrammeId(){return programmeId;}
    public UUID getFacultyId(){return facultyId;}
    public UUID getDepartmentId(){return departmentId;}
    public UUID getProgrammeVersionId(){return programmeVersionId;}
    public UUID getAcademicYearId(){return academicYearId;}
    public UUID getSemesterId(){return semesterId;}
    public Integer getYearOfStudy(){return yearOfStudy;}
    public String getStudyMode(){return studyMode;}
    public String getStudentCategory(){return studentCategory;}
    public UUID getCampusId(){return campusId;}
    public String getAdmissionCategory(){return admissionCategory;}
    public String getCurrency(){return currency;}
    public boolean isActive(){return active;}
    public void setFacultyId(UUID facultyId){this.facultyId=facultyId;}
    public void setDepartmentId(UUID departmentId){this.departmentId=departmentId;}
    public void setProgrammeVersionId(UUID programmeVersionId){this.programmeVersionId=programmeVersionId;}
    public void setAcademicYearId(UUID academicYearId){this.academicYearId=academicYearId;}
    public void setSemesterId(UUID semesterId){this.semesterId=semesterId;}
    public void setYearOfStudy(Integer yearOfStudy){this.yearOfStudy=yearOfStudy;}
    public void setStudyMode(String studyMode){this.studyMode=studyMode;}
    public void setStudentCategory(String studentCategory){this.studentCategory=studentCategory;}
    public void setCampusId(UUID campusId){this.campusId=campusId;}
    public void setAdmissionCategory(String admissionCategory){this.admissionCategory=admissionCategory;}
    public void setActive(boolean active){this.active=active;}
}