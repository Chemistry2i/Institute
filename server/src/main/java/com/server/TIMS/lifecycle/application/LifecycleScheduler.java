package com.server.TIMS.lifecycle.application;

import com.server.TIMS.lifecycle.domain.FinancialHold;
import com.server.TIMS.lifecycle.domain.PaymentPlanInstalment;
import com.server.TIMS.lifecycle.repository.FinancialHoldRepository;
import com.server.TIMS.lifecycle.repository.PaymentPlanInstalmentRepository;
import com.server.TIMS.lifecycle.repository.StudentPaymentPlanRepository;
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

    public LifecycleScheduler(
            PaymentPlanInstalmentRepository instalments,
            StudentPaymentPlanRepository paymentPlans,
            FinancialHoldRepository holds) {
        this.instalments = instalments;
        this.paymentPlans = paymentPlans;
        this.holds = holds;
    }

    @Scheduled(cron = "0 0 8 * * *")
    @Transactional
    public void processOverduePaymentPlanInstalments() {
        LocalDate today = LocalDate.now();
        List<PaymentPlanInstalment> all = instalments.findAll();
        for (PaymentPlanInstalment inst : all) {
            if ("PENDING".equals(inst.getStatus()) && inst.getDueOn() != null && inst.getDueOn().isBefore(today)) {
                inst.markOverdue();
                instalments.save(inst);
                paymentPlans.findById(inst.getPaymentPlanId()).ifPresent(plan -> {
                    boolean hasHold = !holds.findByInstitutionIdAndStudentIdAndActiveTrue(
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
