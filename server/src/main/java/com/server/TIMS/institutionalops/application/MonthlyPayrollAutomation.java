package com.server.TIMS.institutionalops.application;

import com.server.TIMS.institutionalops.repository.StaffPayrollProfileRepository;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.UUID;

@Component
public class MonthlyPayrollAutomation {
    private final StaffPayrollProfileRepository profiles;
    private final PayrollCalculationService payroll;

    public MonthlyPayrollAutomation(StaffPayrollProfileRepository profiles, PayrollCalculationService payroll) {
        this.profiles = profiles;
        this.payroll = payroll;
    }

    @Scheduled(cron = "${app.payroll.monthly-generation-cron:0 10 2 * * *}")
    public void generatePreviousMonthPayroll() {
        LocalDate today = LocalDate.now();
        YearMonth period = YearMonth.from(today).minusMonths(1);
        LocalDate payDate = period.plusMonths(1).atDay(1);
        profiles.findAllByActiveTrue().stream()
            .map(profile -> profile.getInstitutionId())
            .distinct()
            .forEach(institutionId -> generateFor(institutionId, period, payDate));
    }

    private void generateFor(UUID institutionId, YearMonth period, LocalDate payDate) {
        payroll.generateMonthlyFor(institutionId, period, payDate);
    }
}
