package com.server.TIMS.reports.api;

import java.util.Map;

public final class ReportDtos {
    private ReportDtos() {}

    public record Summary(long students, long activeStudents, long applications, long invoices,
                          long overdueLoans, long queuedNotifications, long failedNotifications,
                          long sentNotifications, Map<String, Long> admissionsByStage) {}
}
