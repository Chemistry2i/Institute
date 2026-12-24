package com.server.TIMS.graduation.domain;

import com.server.TIMS.common.domain.InstitutionScopedEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

@Entity(name = "GraduationAlumniProfile")
@Table(name = "alumni_profiles")
public class AlumniProfile extends InstitutionScopedEntity {
    @Column(name = "student_id", nullable = false, length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID studentId;

    @Column(name = "candidate_id", length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID candidateId;

    @Column(name = "graduated_on", nullable = false)
    private LocalDate graduatedOn;

    @Column(name = "preferred_email", nullable = false, length = 180)
    private String preferredEmail;

    @Column(name = "preferred_phone", length = 40)
    private String preferredPhone;

    @Column(name = "contact_consent", nullable = false)
    private boolean contactConsent;

    @Column(name = "current_employer", length = 180)
    private String currentEmployer;

    @Column(name = "occupation", length = 140)
    private String occupation;

    @Column(length = 120)
    private String city;

    @Column(name = "linkedin_url", length = 500)
    private String linkedinUrl;

    @Column(name = "engagement_notes", nullable = false, length = 3000)
    private String engagementNotes = "";

    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt = Instant.now();

    protected AlumniProfile() {}

    public AlumniProfile(UUID studentId, UUID candidateId, LocalDate graduatedOn, String preferredEmail,
                         String preferredPhone) {
        this.studentId = studentId;
        this.candidateId = candidateId;
        this.graduatedOn = graduatedOn;
        this.preferredEmail = preferredEmail;
        this.preferredPhone = preferredPhone;
    }

    public UUID getStudentId() { return studentId; }
    public UUID getCandidateId() { return candidateId; }
    public LocalDate getGraduatedOn() { return graduatedOn; }
    public String getPreferredEmail() { return preferredEmail; }
    public String getPreferredPhone() { return preferredPhone; }
    public boolean isContactConsent() { return contactConsent; }
    public String getCurrentEmployer() { return currentEmployer; }
    public String getOccupation() { return occupation; }
    public String getCity() { return city; }
    public String getLinkedinUrl() { return linkedinUrl; }
    public String getEngagementNotes() { return engagementNotes; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }

    public void update(String preferredEmail, String preferredPhone, boolean contactConsent,
                      String currentEmployer, String occupation, String city,
                      String linkedinUrl, String engagementNotes) {
        this.preferredEmail = preferredEmail;
        this.preferredPhone = preferredPhone;
        this.contactConsent = contactConsent;
        this.currentEmployer = currentEmployer;
        this.occupation = occupation;
        this.city = city;
        this.linkedinUrl = linkedinUrl;
        this.engagementNotes = engagementNotes;
        this.updatedAt = Instant.now();
    }
}
