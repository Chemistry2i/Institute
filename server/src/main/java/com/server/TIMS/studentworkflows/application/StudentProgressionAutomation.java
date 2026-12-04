package com.server.TIMS.studentworkflows.application;

import com.server.TIMS.academic.repository.AcademicPeriodRepository;
import com.server.TIMS.institution.repository.InstitutionRepository;
import com.server.TIMS.security.TenantContext;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.LocalDate;

@Component
public class StudentProgressionAutomation {
    private final InstitutionRepository institutions;
    private final AcademicPeriodRepository periods;
    private final StudentWorkflowService workflows;

    public StudentProgressionAutomation(InstitutionRepository institutions, AcademicPeriodRepository periods,
                                        StudentWorkflowService workflows) {
        this.institutions = institutions;
        this.periods = periods;
        this.workflows = workflows;
    }

    @Scheduled(cron = "0 15 1 * * *")
    public void evaluateCompletedPeriods() {
        for (var institution : institutions.findAll()) {
            if (!institution.isActive()) continue;
            try {
                TenantContext.setInstitutionId(institution.getId());
                periods.findAllByInstitutionId(institution.getId()).stream()
                    .filter(period -> period.getEndsOn().isBefore(LocalDate.now()))
                    .forEach(period -> workflows.evaluatePeriodProbation(period.getId()));
            } catch (RuntimeException ignored) {
                // Continue evaluating other institutions on the next scheduled run.
            } finally {
                TenantContext.clear();
            }
        }
    }
}
