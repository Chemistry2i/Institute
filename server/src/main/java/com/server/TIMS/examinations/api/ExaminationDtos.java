package com.server.TIMS.examinations.api;
import com.server.TIMS.examinations.domain.*;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.util.*;
public final class ExaminationDtos {
    public record ComponentRequest(@NotBlank @Size(max=24) String code,@NotBlank @Size(max=150) String name,
                                   @NotNull UUID offeringId,@NotNull BigDecimal weight,@NotNull BigDecimal maximumScore){}
    public record ComponentResponse(UUID id,UUID offeringId,String code,String name,BigDecimal weight,BigDecimal maximumScore,AssessmentStatus status){}
    public record MarkRequest(@NotNull UUID studentId,@NotNull BigDecimal score){}
    public record MarkResponse(UUID id,UUID componentId,UUID studentId,BigDecimal score,MarkStatus status){}
    public record MarkImportResponse(boolean imported,String reason,MarkResponse mark){}
    public record AssignedStudentResponse(UUID id,String studentNumber,String firstName,String lastName){}
    public record LecturerOfferingResponse(UUID id,String courseCode,String courseTitle,String academicYear,
                                           String semester,String cohort){}
    public record ResultRequest(@NotNull UUID offeringId,@NotNull UUID studentId,@NotNull UUID gradingScaleId){}
    public record ResultResponse(UUID id,UUID offeringId,UUID studentId,UUID gradingScaleId,
                                 BigDecimal courseworkMark,BigDecimal examMark,BigDecimal totalScore,
                                 String grade,BigDecimal gradePoints,boolean passStatus,ResultStatus status,
                                 UUID moderatedBy,java.time.LocalDateTime moderatedAt,Boolean moderationApproved,String moderationNote,
                                 UUID approvedBy,java.time.LocalDateTime approvedAt,String approvalNote){
        public ResultResponse(UUID id, UUID offeringId, UUID studentId, UUID gradingScaleId,
                              BigDecimal totalScore, String grade, BigDecimal gradePoints,
                              boolean passStatus, ResultStatus status) {
            this(id, offeringId, studentId, gradingScaleId, null, null, totalScore,
                grade, gradePoints, passStatus, status, null, null, null, null, null, null, null);
        }
    }
    public record ModerationDecision(@NotBlank @Size(max=500) String note,@NotNull Boolean approved){}
    public record ApprovalDecision(@NotBlank @Size(max=500) String note){}
    public record CorrectionRequest(@NotNull UUID courseResultId,@NotBlank @Size(max=500) String reason,@NotNull BigDecimal newTotal){}
    public record CorrectionResponse(UUID id,UUID courseResultId,String reason,BigDecimal previousTotal,BigDecimal newTotal,
                                     CorrectionStatus status,UUID reviewedBy,java.time.LocalDateTime reviewedAt,String reviewNote){}
    public record CorrectionDecision(@NotBlank @Size(max=500) String note,@NotNull Boolean approved){}
    public record TranscriptResponse(UUID studentId,BigDecimal gpa,BigDecimal cgpa,String progression,List<ResultResponse> publishedResults){}
    public record AwardClassificationRuleRequest(
        @NotBlank @Size(max=80) String classification,
        @NotNull @DecimalMin("0.000") @Digits(integer=7,fraction=3) BigDecimal minimumCgpa,
        @DecimalMin("0.000") @Digits(integer=7,fraction=3) BigDecimal maximumCgpa) {}
    public record AwardClassificationRulesRequest(
        @NotEmpty List<@Valid AwardClassificationRuleRequest> rules) {}
    public record AwardClassificationRuleResponse(
        UUID id,UUID programmeId,String classification,BigDecimal minimumCgpa,BigDecimal maximumCgpa) {}
    public record AwardClassificationResponse(
        UUID studentId,UUID programmeId,BigDecimal cgpa,String classification,boolean rulesConfigured) {}
    public record ExternalExaminerGrantRequest(
        @NotNull UUID academicPeriodId,@NotBlank @Size(max=150) String examinerName,
        @NotNull java.time.Instant expiresAt) {}
    public record ExternalExaminerGrantResponse(
        UUID id,UUID academicPeriodId,String examinerName,java.time.Instant expiresAt,
        java.time.Instant revokedAt,java.time.Instant createdAt) {}
    public record ExternalExaminerGrantIssuedResponse(
        ExternalExaminerGrantResponse grant,String accessToken) {}
    public record ExternalExaminerScriptResponse(
        UUID academicPeriodId,String examinerName,java.time.Instant expiresAt,
        List<ExternalExaminerScriptRow> scripts) {}
    public record ExternalExaminerScriptRow(
        String courseCode,String courseTitle,String scriptCode,java.math.BigDecimal anonymousMark,String status) {}
    public record ExternalExaminerModerationRequest(
        @NotBlank @Pattern(regexp="APPROVE|REQUEST_CHANGES") String decision,
        @NotBlank @Size(max=1000) String note,
        @NotBlank @Size(max=80) String scriptCode) {}
    public record ExternalExaminerModerationResponse(
        UUID grantId,String examinerName,String scriptCode,String decision,String note,
        java.time.Instant submittedAt) {}
    public record ExternalExaminerMarksheetSignoffRequest(
        @NotNull UUID courseUnitId,
        @NotBlank @Pattern(regexp="APPROVE|REQUEST_CHANGES") String decision,
        @NotBlank @Size(max=1000) String note) {}
    public record ExternalExaminerMarksheetSignoffResponse(
        UUID grantId,UUID courseUnitId,String examinerName,String decision,String note,
        java.time.Instant signedAt) {}
    public record ComponentStatusCount(AssessmentStatus status,long count){}
    public record MarkStatusCount(MarkStatus status,long count){}
    public record ResultStatusCount(ResultStatus status,long count){}
    public record CorrectionStatusCount(CorrectionStatus status,long count){}
    public record DashboardSummaryResponse(List<ComponentStatusCount> components,List<MarkStatusCount> marks,
                                           List<ResultStatusCount> results,List<CorrectionStatusCount> corrections,
                                           long publishedPassedResults,long publishedFailedResults,
                                           long progressionEligibleStudents,long progressionIneligibleStudents){}
    public record LecturerDashboardSummaryResponse(long assignedOfferings,List<ComponentStatusCount> components,
                                                   List<MarkStatusCount> marks,List<ResultStatusCount> results){}
}
