package com.server.TIMS.institutionalops.domain;

import com.server.TIMS.common.domain.InstitutionScopedEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;

import java.time.Instant;

@Entity
@Table(name = "staff_appraisals")
public class StaffAppraisal extends InstitutionScopedEntity {
    @Column(name = "staff_name", nullable = false, length = 160)
    private String staffName;

    @Column(name = "staff_number", nullable = false, length = 60)
    private String staffNumber;

    @Column(name = "review_period", nullable = false, length = 60)
    private String reviewPeriod;

    @Column(name = "objectives_summary", nullable = false, length = 1000)
    private String objectivesSummary;

    @Column(nullable = false)
    private int score;

    @Column(nullable = false, length = 40)
    private String rating;

    @Column(name = "reviewer_notes", length = 500)
    private String reviewerNotes;

    @Column(nullable = false, length = 30)
    private String status = "SUBMITTED";

    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();

    protected StaffAppraisal() {}

    public StaffAppraisal(String staffName, String staffNumber, String reviewPeriod,
                          String objectivesSummary, int score, String rating, String reviewerNotes) {
        this.staffName = staffName;
        this.staffNumber = staffNumber;
        this.reviewPeriod = reviewPeriod;
        this.objectivesSummary = objectivesSummary;
        this.score = score;
        this.rating = rating;
        this.reviewerNotes = reviewerNotes;
    }

    public void setStatus(String status) { this.status = status; }

    public String getStaffName() { return staffName; }
    public String getStaffNumber() { return staffNumber; }
    public String getReviewPeriod() { return reviewPeriod; }
    public String getObjectivesSummary() { return objectivesSummary; }
    public int getScore() { return score; }
    public String getRating() { return rating; }
    public String getReviewerNotes() { return reviewerNotes; }
    public String getStatus() { return status; }
    public Instant getCreatedAt() { return createdAt; }
}
