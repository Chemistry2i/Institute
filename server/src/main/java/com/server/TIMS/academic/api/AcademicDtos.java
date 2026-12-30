package com.server.TIMS.academic.api;

import com.server.TIMS.academic.domain.Semester;
import com.server.TIMS.academic.domain.AcademicUnitType;
import com.server.TIMS.academic.domain.CurriculumRequirementType;
import com.server.TIMS.academic.domain.CurriculumStatus;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

public final class AcademicDtos {
    private AcademicDtos() {}

    public record InstitutionOverviewResponse(String institutionName, String institutionCode, long students,
                                              long campuses, long faculties, long departments,
                                              long programmes, long courseUnits) {}
    public record AcademicRecordStudentCountResponse(long studentCount) {}

    public record CreateProgrammeRequest(@NotBlank @Size(max = 20) String code, @NotBlank @Size(max = 150) String name,
                                         @Size(max = 100) String faculty, @Positive int durationYears,
                                         @Positive int totalCredits, UUID departmentId) {}
    public record ProgrammeResponse(UUID id, String code, String name, String faculty, UUID departmentId,
                                    int durationYears, int totalCredits, boolean active) {}
    public record CreateCourseRequest(@NotBlank @Size(max = 20) String code, @NotBlank @Size(max = 150) String title,
                                      @Positive int creditUnits, @NotNull UUID programmeId) {}
    public record CourseResponse(UUID id, String code, String title, int creditUnits, UUID programmeId, boolean active) {}
    public record CreatePeriodRequest(@NotBlank @Size(min = 4, max = 9) String academicYear, @NotNull Semester semester,
                                      @NotNull LocalDate startsOn, @NotNull LocalDate endsOn, boolean active,
                                      LocalDate registrationOpensOn, LocalDate registrationClosesOn) {
        public CreatePeriodRequest(String academicYear, Semester semester, LocalDate startsOn, LocalDate endsOn, boolean active) {
            this(academicYear, semester, startsOn, endsOn, active, null, null);
        }
    }
    public record PeriodResponse(UUID id, String academicYear, Semester semester, LocalDate startsOn, LocalDate endsOn,
                                 boolean active, LocalDate registrationOpensOn, LocalDate registrationClosesOn) {}
    public record AcademicUnitRequest(@NotNull AcademicUnitType type, @NotBlank @Size(max = 24) String code,
                                      @NotBlank @Size(max = 120) String name, UUID parentUnitId, UUID campusId) {
        public AcademicUnitRequest(AcademicUnitType type, String code, String name, UUID parentUnitId) {
            this(type, code, name, parentUnitId, null);
        }
    }
    public record AcademicUnitUpdateRequest(@NotBlank @Size(max = 120) String name, UUID parentUnitId, UUID campusId) {
        public AcademicUnitUpdateRequest(String name, UUID parentUnitId) {
            this(name, parentUnitId, null);
        }
    }
    public record AcademicUnitStatusRequest(boolean active) {}
    public record AcademicUnitResponse(UUID id, AcademicUnitType type, String code, String name,
                                       UUID parentUnitId, String parentName, String deanName,
                                       String hodName, boolean active, UUID campusId) {
        public AcademicUnitResponse(UUID id, AcademicUnitType type, String code, String name,
                                    UUID parentUnitId, String parentName, String deanName,
                                    String hodName, boolean active) {
            this(id, type, code, name, parentUnitId, parentName, deanName, hodName, active, null);
        }
    }
    public record CurriculumItemRequest(@NotNull UUID courseUnitId, @Positive int yearLevel,
                                        @NotNull Semester semester,
                                        @NotNull CurriculumRequirementType requirementType) {}
    public record CreateCurriculumRequest(@NotBlank @Size(max = 24) String code,
                                          @NotBlank @Size(max = 150) String name,
                                          @NotNull UUID programmeId,
                                          @NotBlank @Size(max = 9) String academicYear,
                                          @NotNull List<CurriculumItemRequest> items) {}
    public record CurriculumItemResponse(UUID id, UUID courseUnitId, String courseCode, String courseTitle,
                                         int creditUnits, int yearLevel, Semester semester,
                                         CurriculumRequirementType requirementType) {}
    public record CurriculumResponse(UUID id, String code, String name, UUID programmeId,
                                     String programmeCode, String programmeName, String academicYear,
                                     CurriculumStatus status, LocalDateTime publishedAt,
                                     List<CurriculumItemResponse> items, int totalCredits) {}
    public record PrerequisiteRequest(@NotNull List<UUID> prerequisiteCourseIds) {}
    public record PrerequisiteResponse(UUID courseUnitId, List<UUID> prerequisiteCourseIds) {}
    public record CorequisiteRequest(@NotNull List<UUID> corequisiteCourseIds) {}
    public record CorequisiteResponse(UUID courseUnitId, List<UUID> corequisiteCourseIds) {}
    public record CurriculumAuditResponse(UUID studentId, UUID curriculumId, String curriculumCode,
                                          int requiredCredits, int completedRequiredCredits,
                                          int electiveCredits, int completedElectiveCredits,
                                          int auditedCredits, int completedAuditedCredits,
                                          int remainingCredits, boolean graduationRequirementsMet,
                                          List<String> outstandingRequiredCourses) {}
    public record GradeBandRequest(@NotBlank @Size(max = 10) String grade,
                                   @NotNull BigDecimal minimumScore,
                                   @NotNull BigDecimal maximumScore,
                                   BigDecimal gradePoints,
                                   boolean passGrade) {}
    public record CreateGradingScaleRequest(@NotBlank @Size(max = 24) String code,
                                            @NotBlank @Size(max = 150) String name,
                                            @NotBlank @Size(max = 40) String awardLevel,
                                            @NotBlank @Size(max = 30) String scaleType,
                                            @NotNull BigDecimal minimumScore,
                                            @NotNull BigDecimal maximumScore,
                                            @NotNull BigDecimal passMark,
                                            @NotNull LocalDate effectiveFrom,
                                            @NotNull List<GradeBandRequest> bands) {}
    public record GradeBandResponse(UUID id, String grade, BigDecimal minimumScore,
                                    BigDecimal maximumScore, BigDecimal gradePoints, boolean passGrade) {}
    public record GradingScaleResponse(UUID id, String code, String name, String awardLevel,
                                       String scaleType, BigDecimal minimumScore,
                                       BigDecimal maximumScore, BigDecimal passMark,
                                       LocalDate effectiveFrom, LocalDate effectiveTo,
                                       boolean active, List<GradeBandResponse> bands) {}
}
