package com.server.TIMS.enterprise.domain;

import com.server.TIMS.common.domain.InstitutionScopedEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
import java.time.Instant;
import java.util.UUID;

@Entity(name = "EnterpriseAlumniProfile")
@Table(name = "enterprise_alumni_profiles")
public class AlumniProfile extends InstitutionScopedEntity {
    @Column(name = "student_id", nullable = false, length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID studentId;
    @Column(name = "graduation_year", nullable = false)
    private int graduationYear;
    @Column(name = "programme_name", nullable = false, length = 200)
    private String programmeName;
    @Column(name = "award_classification", length = 80)
    private String awardClassification;
    @Column(length = 180)
    private String employer;
    @Column(name = "job_title", length = 160)
    private String jobTitle;
    @Column(length = 160)
    private String email;
    @Column(length = 60)
    private String phone;
    @Column(name = "mentorship_opt_in", nullable = false)
    private boolean mentorshipOptIn;
    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();

    protected AlumniProfile() {}

    public AlumniProfile(UUID studentId, int graduationYear, String programmeName, String awardClassification,
                         String employer, String jobTitle, String email, String phone, boolean mentorshipOptIn) {
        this.studentId = studentId;
        this.graduationYear = graduationYear;
        this.programmeName = programmeName;
        this.awardClassification = awardClassification;
        this.employer = employer;
        this.jobTitle = jobTitle;
        this.email = email;
        this.phone = phone;
        this.mentorshipOptIn = mentorshipOptIn;
    }

    public UUID getStudentId() { return studentId; }
    public int getGraduationYear() { return graduationYear; }
    public String getProgrammeName() { return programmeName; }
    public String getAwardClassification() { return awardClassification; }
    public String getEmployer() { return employer; }
    public String getJobTitle() { return jobTitle; }
    public String getEmail() { return email; }
    public String getPhone() { return phone; }
    public boolean isMentorshipOptIn() { return mentorshipOptIn; }
    public Instant getCreatedAt() { return createdAt; }

    public void updateSelfServiceDetails(String employer, String jobTitle, String email, String phone, boolean mentorshipOptIn) {
        this.employer = employer;
        this.jobTitle = jobTitle;
        if (email != null && !email.isBlank()) this.email = email;
        this.phone = phone;
        this.mentorshipOptIn = mentorshipOptIn;
    }
}
