package com.server.TIMS.teaching.domain;

import com.server.TIMS.common.domain.InstitutionScopedEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
import java.util.UUID;

@Entity
@Table(name="course_offerings")
public class CourseOffering extends InstitutionScopedEntity {
    @Column(name="course_unit_id",nullable=false,length=36) @JdbcTypeCode(SqlTypes.CHAR) private UUID courseUnitId;
    @Column(name="academic_period_id",nullable=false,length=36) @JdbcTypeCode(SqlTypes.CHAR) private UUID academicPeriodId;
    @Column(name="programme_id",nullable=false,length=36) @JdbcTypeCode(SqlTypes.CHAR) private UUID programmeId;
    @Column(length=100) private String cohort;
    @Column(nullable=false) private int capacity;
    @Column(name="assigned_staff_id",length=36) @JdbcTypeCode(SqlTypes.CHAR) private UUID assignedStaffId;
    @Column(name="campus_id",length=36) @JdbcTypeCode(SqlTypes.CHAR) private UUID campusId;
    @Column(nullable=false) private boolean active=true;
    protected CourseOffering(){}
    public CourseOffering(UUID courseUnitId,UUID academicPeriodId,UUID programmeId,String cohort,int capacity,UUID assignedStaffId){
        this.courseUnitId=courseUnitId;this.academicPeriodId=academicPeriodId;this.programmeId=programmeId;this.cohort=cohort;this.capacity=capacity;this.assignedStaffId=assignedStaffId;
    }
    public UUID getCourseUnitId(){return courseUnitId;} public UUID getAcademicPeriodId(){return academicPeriodId;} public UUID getProgrammeId(){return programmeId;}
    public String getCohort(){return cohort;} public int getCapacity(){return capacity;} public UUID getAssignedStaffId(){return assignedStaffId;} public UUID getCampusId(){return campusId;} public boolean isActive(){return active;}
    public void assignStaff(UUID staffId){this.assignedStaffId=staffId;}
    public void assignCampus(UUID campusId){this.campusId=campusId;}
}
