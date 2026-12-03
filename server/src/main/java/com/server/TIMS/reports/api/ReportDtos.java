package com.server.TIMS.reports.api;

import java.util.Map;

public final class ReportDtos {
    private ReportDtos() {}

    public record PeriodComparison(long currentPeriod, long previousPeriod) {}

    public record Summary(long students, long activeStudents, long applications, long invoices,
                          long overdueLoans, long queuedNotifications, long failedNotifications,
                          long sentNotifications, long staff, long registeredStudents,
                          long publishedResults, Map<String, Long> admissionsByStage,
                          Map<String, PeriodComparison> changes) {}
}
