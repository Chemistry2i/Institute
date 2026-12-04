package com.server.TIMS.reports.api;

import com.server.TIMS.reports.application.ReportService;
import com.server.TIMS.reports.application.ReportQueryService;
import com.server.TIMS.reports.application.ReportScheduleService;
import com.server.TIMS.reports.application.ReportAccessPolicy;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/reports")
public class ReportController {
    private final ReportService service;
    private final ReportQueryService queryService;
    private final ReportScheduleService scheduleService;
    private final ReportAccessPolicy accessPolicy;

    public ReportController(ReportService service, ReportQueryService queryService,
                            ReportScheduleService scheduleService, ReportAccessPolicy accessPolicy) {
        this.service = service;
        this.queryService = queryService;
        this.scheduleService = scheduleService;
        this.accessPolicy = accessPolicy;
    }

    @GetMapping("/institutional")
    @PreAuthorize("hasAuthority('reports:read')")
    public ReportDtos.Summary institutional(@RequestParam(required = false) UUID academicPeriodId,
                                            @RequestParam(required = false) String currency) {
        return service.summary(academicPeriodId, currency);
    }

    @GetMapping("/dashboard-options")
    @PreAuthorize("hasAuthority('reports:read')")
    public ReportDtos.DashboardOptions dashboardOptions() {
        return service.dashboardOptions();
    }

    @GetMapping("/options")
    @PreAuthorize("hasAuthority('reports:read')")
    public ReportDtos.ReportOptions options() {
        return queryService.options();
    }

    @GetMapping("/data")
    @PreAuthorize("hasAuthority('reports:read')")
    public ReportDtos.ReportData data(
        @RequestParam ReportDtos.ReportType type,
        @RequestParam(required = false) UUID academicPeriodId,
        @RequestParam(required = false) UUID programmeId,
        @RequestParam(required = false) String currency,
        @RequestParam(required = false) String intake,
        @RequestParam(required = false) LocalDate from,
        @RequestParam(required = false) LocalDate to) {
        accessPolicy.assertCanRead(type);
        return queryService.report(type, new ReportDtos.ReportFilter(
            academicPeriodId, programmeId, currency, intake, from, to));
    }

    @GetMapping("/drilldown")
    @PreAuthorize("hasAuthority('reports:read')")
    public org.springframework.data.domain.Page<ReportDtos.DrilldownRecord> drilldown(
        @RequestParam ReportDtos.ReportType type,
        @RequestParam(required = false) UUID academicPeriodId,
        @RequestParam(required = false) UUID programmeId,
        @RequestParam(required = false) String currency,
        @RequestParam(required = false) String intake,
        @RequestParam(required = false) LocalDate from,
        @RequestParam(required = false) LocalDate to,
        @RequestParam(required = false) String category,
        @RequestParam(required = false) String query,
        @RequestParam(defaultValue = "0") int page,
        @RequestParam(defaultValue = "25") int size) {
        if (page < 0 || size < 1 || size > 100) {
            throw new IllegalArgumentException("Page must be non-negative and size must be between 1 and 100");
        }
        accessPolicy.assertCanRead(type);
        return queryService.drilldown(type, new ReportDtos.ReportFilter(
            academicPeriodId, programmeId, currency, intake, from, to), category, query, page, size);
    }

    @GetMapping("/schedules")
    @PreAuthorize("hasAuthority('reports:read')")
    public List<ReportDtos.ScheduleResponse> schedules() {
        return scheduleService.list();
    }

    @PostMapping("/schedules")
    @PreAuthorize("hasAuthority('reports:read')")
    public ResponseEntity<ReportDtos.ScheduleResponse> createSchedule(
        @Valid @RequestBody ReportDtos.ScheduleRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(scheduleService.create(request));
    }

    @PostMapping("/schedules/{id}/run")
    @PreAuthorize("hasAuthority('reports:read')")
    public ReportDtos.ScheduleResponse runScheduleNow(@PathVariable UUID id) {
        return scheduleService.runNow(id);
    }

    @PostMapping("/schedules/{id}/resume")
    @PreAuthorize("hasAuthority('reports:read')")
    public ReportDtos.ScheduleResponse resumeSchedule(@PathVariable UUID id) {
        return scheduleService.resume(id);
    }

    @DeleteMapping("/schedules/{id}")
    @PreAuthorize("hasAuthority('reports:read')")
    public ReportDtos.ScheduleResponse cancelSchedule(@PathVariable UUID id) {
        return scheduleService.cancel(id);
    }
}
