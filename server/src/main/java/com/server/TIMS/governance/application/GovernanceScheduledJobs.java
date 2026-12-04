package com.server.TIMS.governance.application;

import com.server.TIMS.institution.domain.Institution;
import com.server.TIMS.institution.repository.InstitutionRepository;
import com.server.TIMS.security.TenantContext;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.Instant;

@Component
public class GovernanceScheduledJobs {
    private final InstitutionRepository institutions;
    private final ApprovalEngineService approvalEngine;
    private final GovernanceService governanceService;

    public GovernanceScheduledJobs(
            InstitutionRepository institutions,
            ApprovalEngineService approvalEngine,
            GovernanceService governanceService) {
        this.institutions = institutions;
        this.approvalEngine = approvalEngine;
        this.governanceService = governanceService;
    }

    @Scheduled(fixedDelayString = "${app.governance.sla-poll-interval-ms:900000}")
    public void processApprovalSlaEscalations() {
        Instant now = Instant.now();
        for (Institution institution : institutions.findAll()) {
            if (!institution.isActive()) continue;
            TenantContext.setInstitutionId(institution.getId());
            try {
                approvalEngine.checkSlaEscalations(now);
            } finally {
                TenantContext.clear();
            }
        }
    }

    @Scheduled(cron = "${app.governance.coverage-cron:0 0 6 * * *}")
    public void flagDelayedCourseCoverage() {
        for (Institution institution : institutions.findAll()) {
            if (!institution.isActive()) continue;
            TenantContext.setInstitutionId(institution.getId());
            try {
                governanceService.notifyDelayedCoverageForCurrentTenant(null);
            } finally {
                TenantContext.clear();
            }
        }
    }
}
