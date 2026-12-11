package com.server.TIMS.student.application;

import com.server.TIMS.finance.api.FinanceDtos;
import com.server.TIMS.finance.application.FinanceService;
import com.server.TIMS.finance.application.StudentInvoicePaymentService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
public class StudentFinanceSelfService {
    private final CurrentStudentProvider currentStudent;
    private final FinanceService finance;
    private final StudentInvoicePaymentService invoicePayments;

    public StudentFinanceSelfService(CurrentStudentProvider currentStudent, FinanceService finance,
                                     StudentInvoicePaymentService invoicePayments) {
        this.currentStudent = currentStudent;
        this.finance = finance;
        this.invoicePayments = invoicePayments;
    }

    @Transactional(readOnly = true)
    public FinanceDtos.AccountStatement myStatement(String currency) {
        requireCurrency(currency);
        return statementForStudent(currentStudent.currentStudent().getId(), currency);
    }

    FinanceDtos.AccountStatement statementForStudent(UUID studentId, String currency) {
        requireCurrency(currency);
        return finance.statement(studentId, currency);
    }

    @Transactional(readOnly = true)
    public List<FinanceDtos.PaymentResponse> myReceipts() {
        return receiptsForStudent(currentStudent.currentStudent().getId());
    }

    @Transactional(readOnly = true)
    public List<FinanceDtos.InvoiceResponse> myOutstandingInvoices() {
        return finance.invoices(currentStudent.currentStudent().getId()).stream()
            .filter(invoice -> invoice.status() == com.server.TIMS.finance.domain.InvoiceStatus.POSTED)
            .filter(invoice -> invoice.outstanding().signum() > 0)
            .toList();
    }

    public FinanceDtos.StudentInvoiceCheckoutResponse startInvoiceCheckout(UUID invoiceId) {
        return invoicePayments.startCheckout(invoiceId);
    }

    public FinanceDtos.StudentInvoicePaymentVerificationResponse verifyInvoicePayment(
        FinanceDtos.StudentInvoicePaymentVerificationRequest request) {
        return invoicePayments.verifyMyPayment(request);
    }

    List<FinanceDtos.PaymentResponse> receiptsForStudent(UUID studentId) {
        return finance.payments(studentId);
    }

    List<FinanceDtos.PaymentResponse> sponsorReceiptsForStudent(UUID studentId, UUID sponsorAccountId) {
        return finance.sponsorPayments(studentId, sponsorAccountId);
    }

    private void requireCurrency(String currency) {
        if (currency == null || !currency.matches("[A-Z]{3}")) {
            throw new IllegalArgumentException("Currency must be a three-letter uppercase code");
        }
    }
}
