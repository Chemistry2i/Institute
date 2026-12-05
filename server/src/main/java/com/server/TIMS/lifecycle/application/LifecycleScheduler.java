package com.server.TIMS.lifecycle.application;

import com.server.TIMS.lifecycle.domain.FinancialHold;
import com.server.TIMS.lifecycle.domain.PaymentPlanInstalment;
import com.server.TIMS.lifecycle.repository.FinancialHoldRepository;
import com.server.TIMS.lifecycle.repository.PaymentPlanInstalmentRepository;
import com.server.TIMS.lifecycle.repository.StudentPaymentPlanRepository;
import com.server.TIMS.notifications.application.NotificationService;
import com.server.TIMS.student.repository.StudentRepository;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;

@Component
public class LifecycleScheduler {
    private final PaymentPlanInstalmentRepository instalments;
    private final StudentPaymentPlanRepository paymentPlans;
    private final FinancialHoldRepository holds;
    private final StudentRepository students;
    private final NotificationService notifications;

    public LifecycleScheduler(
            PaymentPlanInstalmentRepository instalments,
            StudentPaymentPlanRepository paymentPlans,
            FinancialHoldRepository holds,
            StudentRepository students,
            NotificationService notifications) {
        this.instalments = instalments;
        this.paymentPlans = paymentPlans;
        this.holds = holds;
        this.students = students;
        this.notifications = notifications;
    }

    @Scheduled(cron = "0 0 8 * * *")
    @Transactional
    public void processOverduePaymentPlanInstalments() {
        LocalDate today = LocalDate.now();
        List<PaymentPlanInstalment> all = instalments.findAll();
        for (PaymentPlanInstalment inst : all) {
            if (!"PAID".equals(inst.getStatus()) && inst.getDueOn() != null) {
                int daysUntilDue = Math.toIntExact(
                    java.time.temporal.ChronoUnit.DAYS.between(today, inst.getDueOn()));
                if ((daysUntilDue == 7 && inst.getReminder7SentAt() == null)
                    || (daysUntilDue == 1 && inst.getReminder1SentAt() == null)) {
                    int reminderDays = daysUntilDue;
                    paymentPlans.findByIdAndInstitutionId(inst.getPaymentPlanId(), inst.getInstitutionId())
                        .ifPresent(plan -> students.findByIdAndInstitutionId(plan.getStudentId(), plan.getInstitutionId())
                            .ifPresent(student -> {
                                String reminderBody = "Instalment #" + inst.getInstalmentNumber() + " of "
                                    + inst.getAmount() + " is due on " + inst.getDueOn() + ".";
                                notifications.queueScheduledFinanceReminder(plan.getInstitutionId(),
                                    student.getAccountId(), student.getEmail(), student.getPhone(),
                                    "Payment plan instalment due in " + reminderDays + " day(s)",
                                    reminderBody);
                                inst.markReminderSent(reminderDays);
                                instalments.save(inst);
                            }));
                }
            }
            if ("PENDING".equals(inst.getStatus()) && inst.getDueOn() != null && inst.getDueOn().isBefore(today)) {
                inst.markOverdue();
                instalments.save(inst);
                paymentPlans.findByIdAndInstitutionId(inst.getPaymentPlanId(), inst.getInstitutionId()).ifPresent(plan -> {
                    boolean hasHold = !holds.findAllByInstitutionIdAndStudentIdAndActiveTrue(
                        plan.getInstitutionId(), plan.getStudentId()).isEmpty();
                    if (!hasHold) {
                        FinancialHold hold = new FinancialHold(
                            plan.getStudentId(),
                            "Automated hold: overdue payment plan instalment #" + inst.getInstalmentNumber()
                                + " (due " + inst.getDueOn() + ")",
                            null);
                        hold.assignInstitutionId(plan.getInstitutionId());
                        holds.save(hold);
                    }
                });
            }
        }
    }
}
