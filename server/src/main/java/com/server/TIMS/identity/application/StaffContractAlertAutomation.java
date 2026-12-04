package com.server.TIMS.identity.application;

import com.server.TIMS.identity.domain.ContractStatus;
import com.server.TIMS.identity.domain.StaffContract;
import com.server.TIMS.identity.domain.StaffContractAlert;
import com.server.TIMS.identity.repository.StaffContractAlertRepository;
import com.server.TIMS.identity.repository.StaffContractRepository;
import com.server.TIMS.identity.repository.UserAccountRepository;
import com.server.TIMS.notifications.application.NotificationService;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;

@Component
public class StaffContractAlertAutomation {
    private static final List<Integer> REMINDER_DAYS = List.of(60, 30, 14);
    private final StaffContractRepository contracts;
    private final StaffContractAlertRepository alerts;
    private final UserAccountRepository users;
    private final NotificationService notifications;

    public StaffContractAlertAutomation(StaffContractRepository contracts, StaffContractAlertRepository alerts,
                                        UserAccountRepository users, NotificationService notifications) {
        this.contracts = contracts;
        this.alerts = alerts;
        this.users = users;
        this.notifications = notifications;
    }

    @Scheduled(cron = "${app.staff.contract-alert-cron:0 15 6 * * *}")
    @Transactional
    public void createDueAlerts() {
        LocalDate today = LocalDate.now();
        for (StaffContract contract : contracts.findAll()) {
            if (contract.getStatus() != ContractStatus.ACTIVE) continue;
            for (int days : REMINDER_DAYS) {
                LocalDate reminderDate = today.plusDays(days);
                if (reminderDate.equals(contract.getEndsOn())) {
                    createOnce(contract, "CONTRACT_EXPIRY_" + days, today,
                        "Your fixed-term contract expires in " + days + " days.");
                }
                if (reminderDate.equals(contract.getProbationEndsOn())) {
                    createOnce(contract, "PROBATION_END_" + days, today,
                        "Your probation period ends in " + days + " days.");
                }
            }
        }
    }

    private void createOnce(StaffContract contract, String type, LocalDate today, String message) {
        if (alerts.existsByInstitutionIdAndContractIdAndAlertTypeAndAlertDate(
            contract.getInstitutionId(), contract.getId(), type, today)) return;
        StaffContractAlert alert = new StaffContractAlert(contract.getId(), type, today);
        alert.assignInstitutionId(contract.getInstitutionId());
        alerts.save(alert);
        users.findByIdAndInstitutionId(contract.getAccountId(), contract.getInstitutionId()).ifPresent(account ->
            notifications.queueSystemEmail(contract.getInstitutionId(), account.getId(), account.getEmail(),
                "Staff employment reminder", message + " Contract reference: " + contract.getReference()
                    + ". Please contact Human Resources if you have questions."));
    }
}
