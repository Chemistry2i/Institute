package com.server.TIMS.reports.api;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public final class ReportDtos {
    private ReportDtos() {}

    public record PeriodComparison(long currentPeriod, long previousPeriod) {}
    public record FacultyTotal(String faculty, long students) {}
    public record TrendPoint(String month, long newStudents, long applications, long registrations,
                             long enrolledApplications, long publishedResults, long passedResults,
                             long attendanceRecords, long countedAttendanceRecords, long presentRecords,
                             long workloadAssignments, BigDecimal workloadHours) {}
    public record AcademicPeriodGpa(UUID academicPeriodId, String academicYear, String semester,
                                   LocalDate periodStartsOn, BigDecimal averageGpa, long students) {}
    public record AcademicPeriodOption(UUID id, String label, boolean active) {}
    public record DashboardOptions(UUID institutionId, String institutionName, String institutionCode,
                                   String defaultCurrency, List<AcademicPeriodOption> academicPeriods,
                                   List<String> currencies) {}

    public record Summary(long students, long activeStudents, long applications, long invoices,
                          long overdueLoans, long queuedNotifications, long failedNotifications,
                          long sentNotifications, long staff, long registeredStudents,
                          long publishedResults, Map<String, Long> admissionsByStage,
                          Map<String, PeriodComparison> changes, UUID academicPeriodId, String currency,
                          BigDecimal invoicedAmount, BigDecimal ledgerBalance,
                          List<FacultyTotal> facultyTotals, List<TrendPoint> trends,
                          List<AcademicPeriodGpa> academicPeriodGpas,
                          long progressionEligibleStudents, long progressionIneligibleStudents,
                          long campuses, long faculties, long departments, long programmes, long courseUnits) {}

    public enum ReportType {
        FINANCE, ACADEMIC_OUTCOMES, REGISTRATION, ATTENDANCE, ADMISSIONS, STAFF_WORKLOAD, LIBRARY_CLEARANCE
    }

    public enum ReportFrequency { DAILY, WEEKLY, MONTHLY }
    public enum ReportFormat { CSV, PDF }

    public record ReportFilter(UUID academicPeriodId, UUID programmeId, String currency, String intake,
                               LocalDate from, LocalDate to) {}
    public record ReportRow(String label, long count, BigDecimal amount) {}
    public record ReportData(ReportType type, String title, ReportFilter filters, String institutionName,
                             String currency, List<ReportRow> rows, List<ReportRow> gradeDistribution,
                             long sourceCount, long reportedCount, BigDecimal amountTotal,
                             BigDecimal sourceAmountTotal, BigDecimal ledgerBalance,
                             long passed, long failed, boolean reconciled, Instant generatedAt) {}
    public record ProgrammeOption(UUID id, String code, String name) {}
    public record ReportOptions(String institutionName, String institutionTimezone, String defaultCurrency,
                                List<AcademicPeriodOption> academicPeriods, List<String> currencies,
                                List<ProgrammeOption> programmes, List<String> admissionPeriods) {}
    public record ScheduleRequest(@NotNull ReportType reportType, ReportFilter filters,
                                  @NotEmpty @Size(max = 10) List<@NotBlank @Email @Size(max = 180) String> recipients,
                                  @NotNull ReportFrequency frequency, @NotNull ReportFormat format,
                                  @NotNull LocalDateTime startsAt) {}
    public record ScheduleResponse(UUID id, ReportType reportType, ReportFilter filters, List<String> recipients,
                                   ReportFormat format,
                                   ReportFrequency frequency, Instant nextRunAt, boolean active,
                                   Instant lastRunAt, String lastError, Instant createdAt) {}
    public record DrilldownRecord(UUID id, String category, String reference, String title,
                                  String secondary, BigDecimal amount, String occurredAt) {}
}
