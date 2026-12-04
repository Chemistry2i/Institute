package com.server.TIMS.reports.application;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.Instant;

@Component
public class ReportScheduleAutomation {
    private final ReportScheduleService schedules;

    public ReportScheduleAutomation(ReportScheduleService schedules) {
        this.schedules = schedules;
    }

    @Scheduled(fixedDelayString = "${app.reports.schedule-poll-interval-ms:60000}")
    public void deliverDueReports() {
        schedules.processDue(Instant.now());
    }
}
