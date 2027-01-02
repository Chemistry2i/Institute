package com.server.TIMS.finance.application;

import com.server.TIMS.academic.repository.AcademicPeriodRepository;
import com.server.TIMS.academic.repository.ProgrammeRepository;
import com.server.TIMS.audit.application.AuditService;
import com.server.TIMS.finance.api.FinanceDtos;
import com.server.TIMS.finance.domain.PaymentReceipt;
import com.server.TIMS.finance.repository.*;
import com.server.TIMS.lifecycle.repository.FinancialHoldRepository;
import com.server.TIMS.lifecycle.repository.PaymentPlanInstalmentRepository;
import com.server.TIMS.identity.domain.UserAccount;
import com.server.TIMS.identity.repository.UserAccountRepository;
import com.server.TIMS.security.TenantContext;
import com.server.TIMS.student.domain.SponsorConsentStatus;
import com.server.TIMS.student.domain.Student;
import com.server.TIMS.student.domain.StudentSponsorRelationship;
import com.server.TIMS.student.repository.StudentRepository;
import com.server.TIMS.student.repository.StudentSponsorRelationshipRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.*;

class FinanceServicePaymentAttributionTest {
    @AfterEach
    void clearTenant() {
        TenantContext.clear();
    }

    @Test
    void rejectsSponsorPayerWithoutCurrentStudentConsent() {
        UUID institutionId = UUID.randomUUID();
        UUID sponsorId = UUID.randomUUID();
        UUID studentId = UUID.randomUUID();
        TenantContext.setInstitutionId(institutionId);

        UserAccount sponsor = mock(UserAccount.class);
        when(sponsor.getId()).thenReturn(sponsorId);
        when(sponsor.isActive()).thenReturn(true);
        when(sponsor.isEmailVerified()).thenReturn(true);
        UserAccountRepository userAccounts = mock(UserAccountRepository.class);
        when(userAccounts.findByEmailIgnoreCaseAndInstitutionId("sponsor@example.test", institutionId))
            .thenReturn(Optional.of(sponsor));
        when(userAccounts.findByIdAndInstitutionId(sponsorId, institutionId)).thenReturn(Optional.of(sponsor));

        StudentSponsorRelationship relationship = mock(StudentSponsorRelationship.class);
        when(relationship.getConsentStatus()).thenReturn(SponsorConsentStatus.PENDING);
        StudentSponsorRelationshipRepository relationships = mock(StudentSponsorRelationshipRepository.class);
        when(relationships.findByInstitutionIdAndStudentIdAndSponsorAccountIdForUpdate(institutionId, studentId, sponsorId))
            .thenReturn(Optional.of(relationship));
        PaymentReceiptRepository payments = mock(PaymentReceiptRepository.class);
        when(payments.findByInstitutionIdAndIdempotencyKey(institutionId, "PAY-KEY")).thenReturn(Optional.empty());
        StudentRepository students = mock(StudentRepository.class);
        when(students.findByIdAndInstitutionIdForUpdate(eq(studentId), eq(institutionId)))
            .thenReturn(Optional.of(mock(Student.class)));

        FinanceService service = service(payments, students, userAccounts, relationships);
        FinanceDtos.PaymentRequest request = new FinanceDtos.PaymentRequest(
            "PAY-100", "PAY-KEY", studentId, "UGX", new BigDecimal("100.0000"),
            "Bank transfer", "sponsor@example.test");

        assertThatThrownBy(() -> service.recordPayment(request))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessage("Sponsor payer must have an active consented relationship with this student");
        verify(payments, never()).save(any(PaymentReceipt.class));
    }

    @Test
    void rejectsIdempotencyReplayWithDifferentSponsorPayer() {
        UUID institutionId = UUID.randomUUID();
        UUID studentId = UUID.randomUUID();
        UUID originalSponsorId = UUID.randomUUID();
        UUID replacementSponsorId = UUID.randomUUID();
        TenantContext.setInstitutionId(institutionId);

        UserAccount replacementSponsor = mock(UserAccount.class);
        when(replacementSponsor.getId()).thenReturn(replacementSponsorId);
        UserAccountRepository userAccounts = mock(UserAccountRepository.class);
        when(userAccounts.findByEmailIgnoreCaseAndInstitutionId("replacement@example.test", institutionId))
            .thenReturn(Optional.of(replacementSponsor));
        PaymentReceipt existing = new PaymentReceipt("PAY-100", "PAY-KEY", studentId, "UGX",
            new BigDecimal("100.0000"), "Bank transfer", originalSponsorId);
        PaymentReceiptRepository payments = mock(PaymentReceiptRepository.class);
        when(payments.findByInstitutionIdAndIdempotencyKey(institutionId, "PAY-KEY"))
            .thenReturn(Optional.of(existing));

        FinanceService service = service(payments, mock(StudentRepository.class), userAccounts,
            mock(StudentSponsorRelationshipRepository.class));
        FinanceDtos.PaymentRequest request = new FinanceDtos.PaymentRequest(
            "PAY-100", "PAY-KEY", studentId, "UGX", new BigDecimal("100.0000"),
            "Bank transfer", "replacement@example.test");

        assertThatThrownBy(() -> service.recordPayment(request))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessage("Idempotency key was already used with different payment details");
    }

    @Test
    void sponsorReceiptQueryIsScopedToInstitutionStudentAndPayer() {
        UUID institutionId = UUID.randomUUID();
        UUID studentId = UUID.randomUUID();
        UUID sponsorId = UUID.randomUUID();
        TenantContext.setInstitutionId(institutionId);
        StudentRepository students = mock(StudentRepository.class);
        when(students.findByIdAndInstitutionId(studentId, institutionId))
            .thenReturn(Optional.of(mock(Student.class)));
        PaymentReceiptRepository payments = mock(PaymentReceiptRepository.class);
        when(payments.findAllByInstitutionIdAndStudentIdAndPayerAccountId(institutionId, studentId, sponsorId))
            .thenReturn(List.of());

        FinanceService service = service(payments, students, mock(UserAccountRepository.class),
            mock(StudentSponsorRelationshipRepository.class));

        assertThat(service.sponsorPayments(studentId, sponsorId)).isEmpty();
        verify(payments).findAllByInstitutionIdAndStudentIdAndPayerAccountId(institutionId, studentId, sponsorId);
    }

    @Test
    void paymentsReceivedTrendIsTenantScopedAndFillsMissingMonths() {
        UUID institutionId = UUID.randomUUID();
        TenantContext.setInstitutionId(institutionId);
        YearMonth currentMonth = YearMonth.now();
        PaymentReceiptRepository.MonthlyPaymentTotal currentTotal =
            mock(PaymentReceiptRepository.MonthlyPaymentTotal.class);
        when(currentTotal.getMonth()).thenReturn(currentMonth.toString());
        when(currentTotal.getCurrency()).thenReturn("UGX");
        when(currentTotal.getAmount()).thenReturn(new BigDecimal("125000"));
        when(currentTotal.getReceiptCount()).thenReturn(2L);

        PaymentReceiptRepository payments = mock(PaymentReceiptRepository.class);
        when(payments.monthlyPaymentsReceived(eq(institutionId), any(LocalDateTime.class), any(LocalDateTime.class)))
            .thenReturn(List.of(currentTotal));
        FinanceService service = service(payments, mock(StudentRepository.class),
            mock(UserAccountRepository.class), mock(StudentSponsorRelationshipRepository.class));

        FinanceDtos.PaymentsReceivedTrend trend = service.paymentsReceivedTrend();

        assertThat(trend.months()).hasSize(12);
        assertThat(trend.months().get(0).month()).isEqualTo(currentMonth.minusMonths(11).toString());
        assertThat(trend.months().get(0).amount()).isEqualByComparingTo(BigDecimal.ZERO);
        assertThat(trend.months().get(11).amount()).isEqualByComparingTo("125000");
        assertThat(trend.months().get(11).receiptCount()).isEqualTo(2);
        verify(payments).monthlyPaymentsReceived(eq(institutionId), any(LocalDateTime.class), any(LocalDateTime.class));
    }

    private FinanceService service(PaymentReceiptRepository payments, StudentRepository students,
                                   UserAccountRepository userAccounts,
                                   StudentSponsorRelationshipRepository relationships) {
        return new FinanceService(
            mock(FeeScheduleRepository.class), mock(FeeScheduleItemRepository.class),
            mock(InvoiceRepository.class), mock(InvoiceLineRepository.class), payments,
            mock(PaymentAllocationRepository.class), mock(PaymentReversalRepository.class),
            mock(LedgerEntryRepository.class), mock(FinanceAdjustmentRepository.class),
            mock(RefundRequestRepository.class), mock(ReconciliationBatchRepository.class),
            mock(ReconciliationItemRepository.class), mock(ReconciliationImportSkipRepository.class),
            students, mock(AcademicPeriodRepository.class),
            mock(ProgrammeRepository.class), mock(AuditService.class), userAccounts, relationships,
            mock(FinancialHoldRepository.class), mock(PaymentPlanInstalmentRepository.class));
    }
}
