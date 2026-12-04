package com.server.TIMS.operations.api;

import com.server.TIMS.operations.application.BackgroundJobService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/administration/jobs")
public class BackgroundJobController {
    private final BackgroundJobService jobs;

    public BackgroundJobController(BackgroundJobService jobs) {
        this.jobs = jobs;
    }

    @GetMapping
    @PreAuthorize("hasAuthority('administration:read')")
    public List<BackgroundJobService.Response> list() {
        return jobs.list();
    }

    @PostMapping("/{jobId}/cancel")
    @PreAuthorize("hasAuthority('administration:manage')")
    public BackgroundJobService.Response cancel(@PathVariable UUID jobId) {
        return jobs.cancel(jobId);
    }

    @PostMapping("/{jobId}/retry")
    @PreAuthorize("hasAuthority('administration:manage')")
    public BackgroundJobService.Response retry(@PathVariable UUID jobId) {
        return jobs.retry(jobId);
    }

    @GetMapping("/metrics")
    @PreAuthorize("hasAuthority('administration:read')")
    public BackgroundJobService.Metrics metrics() {
        return jobs.metrics();
    }

    @PostMapping("/claim-due")
    @PreAuthorize("hasAuthority('administration:manage')")
    public int claimDue() {
        return jobs.claimDueForWorker();
    }
}
