package com.server.TIMS.reports.api;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public final class ReportDtos {
    private ReportDtos() {}

    public record PeriodComparison(long currentPeriod, long previousPeriod) {}
    public record FacultyTotal(String faculty, long students) {}
    public record TrendPoint(String month, long newStudents, long applications, long registrations) {}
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
                          List<FacultyTotal> facultyTotals, List<TrendPoint> trends) {}
}
