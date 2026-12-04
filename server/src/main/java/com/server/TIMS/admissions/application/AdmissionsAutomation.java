package com.server.TIMS.admissions.application;

import com.server.TIMS.institution.repository.InstitutionRepository;
import com.server.TIMS.security.TenantContext;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
public class AdmissionsAutomation {
    private final InstitutionRepository institutions;
    private final AdmissionsService admissions;

    public AdmissionsAutomation(InstitutionRepository institutions, AdmissionsService admissions) {
        this.institutions = institutions;
        this.admissions = admissions;
    }

    @Scheduled(cron = "0 0 8 * * *")
    public void processOfferDeadlines() {
        for (var institution : institutions.findAll()) {
            if (!institution.isActive()) continue;
            try {
                TenantContext.setInstitutionId(institution.getId());
                admissions.processOfferAutomation(institution.getId());
            } catch (RuntimeException ignored) {
                // Continue processing other institutions if one institution's notification fails.
            } finally {
                TenantContext.clear();
            }
        }
    }
}
