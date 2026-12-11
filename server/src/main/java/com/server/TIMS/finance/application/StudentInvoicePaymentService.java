package com.server.TIMS.finance.application;

import com.server.TIMS.admissions.application.FlutterwaveClient;
import com.server.TIMS.finance.api.FinanceDtos;
import com.server.TIMS.finance.domain.Invoice;
import com.server.TIMS.finance.domain.InvoiceStatus;
import com.server.TIMS.finance.domain.StudentInvoicePaymentAttempt;
import com.server.TIMS.finance.domain.StudentInvoicePaymentAttemptStatus;
import com.server.TIMS.finance.repository.InvoiceRepository;
import com.server.TIMS.finance.repository.PaymentAllocationRepository;
import com.server.TIMS.finance.repository.StudentInvoicePaymentAttemptRepository;
import com.server.TIMS.notifications.application.NotificationService;
import com.server.TIMS.security.TenantContext;
import com.server.TIMS.student.application.CurrentStudentProvider;
import com.server.TIMS.student.domain.Student;
import com.server.TIMS.student.repository.StudentRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.net.URI;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.UUID;

@Service
public class StudentInvoicePaymentService {
    private final StudentInvoicePaymentAttemptRepository attempts;
    private final InvoiceRepository invoices;
    private final PaymentAllocationRepository allocations;
    private final StudentRepository students;
    private final CurrentStudentProvider currentStudent;
    private final FinanceService finance;
    private final FlutterwaveClient flutterwave;
    private final NotificationService notifications;
    private final String frontendBaseUrl;

    public StudentInvoicePaymentService(StudentInvoicePaymentAttemptRepository attempts,
                                        InvoiceRepository invoices, PaymentAllocationRepository allocations,
                                        StudentRepository students, CurrentStudentProvider currentStudent,
                                        FinanceService finance, FlutterwaveClient flutterwave,
                                        NotificationService notifications,
                                        @Value("${app.auth.frontend-base-url:http://localhost:3000}") String frontendBaseUrl) {
        this.attempts = attempts;
        this.invoices = invoices;
        this.allocations = allocations;
        this.students = students;
        this.currentStudent = currentStudent;
        this.finance = finance;
        this.flutterwave = flutterwave;
        this.notifications = notifications;
        this.frontendBaseUrl = frontendBaseUrl;
    }

    @Transactional
    public FinanceDtos.StudentInvoiceCheckoutResponse startCheckout(UUID invoiceId) {
        Student student = currentStudent.currentStudent();
        UUID institutionId = TenantContext.requireInstitutionId();
        Invoice invoice = invoices.findByIdAndInstitutionIdForUpdate(invoiceId, institutionId)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Invoice was not found"));
        if (!invoice.getStudentId().equals(student.getId())) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Invoice was not found");
        }
        if (invoice.getStatus() != InvoiceStatus.POSTED) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Only posted invoices can be paid online");
        }

        BigDecimal allocated = allocations.findAllByInstitutionIdAndInvoiceId(institutionId, invoiceId).stream()
            .map(allocation -> allocation.getAmount()).reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal outstanding = invoice.getTotalAmount().subtract(allocated).max(BigDecimal.ZERO);
        try {
            outstanding = outstanding.setScale(2, RoundingMode.UNNECESSARY);
        } catch (ArithmeticException exception) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                "This invoice balance cannot be charged through Flutterwave", exception);
        }
        if (outstanding.signum() <= 0) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "This invoice has no outstanding balance");
        }

        Instant now = Instant.now();
        for (StudentInvoicePaymentAttempt existing : attempts
            .findAllByInstitutionIdAndInvoiceIdAndStatusOrderByCreatedAtDesc(
                institutionId, invoiceId, StudentInvoicePaymentAttemptStatus.PENDING)) {
            if (existing.isCheckoutAvailable(now, outstanding)) {
                return checkoutResponse(existing);
            }
            existing.markExpired();
        }

        String paymentReference = "FWI-" + UUID.randomUUID().toString().replace("-", "");
        Instant expiresAt = now.plus(30, ChronoUnit.MINUTES);
        StudentInvoicePaymentAttempt attempt = new StudentInvoicePaymentAttempt(invoiceId, student.getId(),
            paymentReference, outstanding, invoice.getCurrency(), expiresAt);
        attempt.assignInstitutionId(institutionId);
        String phone = student.getPhone() == null ? "" : student.getPhone();
        String checkoutUrl = flutterwave.createCheckout(paymentReference, outstanding, invoice.getCurrency(),
            student.getEmail(), fullName(student), phone, callbackUrl(),
            "Student invoice payment", "Payment for invoice " + invoice.getInvoiceNumber());
        attempt.setCheckoutUrl(checkoutUrl);
        attempts.save(attempt);
        return checkoutResponse(attempt);
    }

    @Transactional
    public FinanceDtos.StudentInvoicePaymentVerificationResponse verifyMyPayment(
        FinanceDtos.StudentInvoicePaymentVerificationRequest request) {
        Student student = currentStudent.currentStudent();
        UUID institutionId = TenantContext.requireInstitutionId();
        StudentInvoicePaymentAttempt attempt = attempts
            .findByInstitutionIdAndStudentIdAndPaymentReference(
                institutionId, student.getId(), request.paymentReference())
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                "Payment attempt was not found for this student"));
        FlutterwaveClient.VerifiedTransaction transaction = flutterwave.verifyTransaction(request.transactionId());
        if (!attempt.getPaymentReference().equals(transaction.paymentReference())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                "Flutterwave transaction does not match the payment attempt");
        }
        return complete(institutionId, student.getId(), transaction);
    }

    @Transactional
    public void processWebhook(String paymentReference, String transactionId) {
        StudentInvoicePaymentAttempt attempt = attempts.findByPaymentReference(paymentReference).orElse(null);
        if (attempt == null) return;
        FlutterwaveClient.VerifiedTransaction transaction = flutterwave.verifyTransaction(transactionId);
        if (!paymentReference.equals(transaction.paymentReference())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                "Flutterwave webhook reference does not match the verified transaction");
        }
        complete(attempt.getInstitutionId(), attempt.getStudentId(), transaction);
    }

    @Transactional
    public FinanceDtos.StudentInvoicePaymentVerificationResponse complete(
        UUID institutionId, UUID studentId, FlutterwaveClient.VerifiedTransaction transaction) {
        UUID previousInstitutionId = TenantContext.currentInstitutionId().orElse(null);
        TenantContext.setInstitutionId(institutionId);
        try {
            StudentInvoicePaymentAttempt attempt = attempts.findForUpdate(institutionId, transaction.paymentReference())
                .orElseThrow(() -> new IllegalArgumentException("Student invoice payment reference was not found"));
            if (!attempt.getStudentId().equals(studentId)
                || transaction.amount().compareTo(attempt.getAmount()) != 0
                || !transaction.currency().equalsIgnoreCase(attempt.getCurrency())) {
                throw new IllegalArgumentException("Flutterwave transaction does not match the stored invoice payment");
            }
            Invoice invoice = invoices.findByIdAndInstitutionId(attempt.getInvoiceId(), institutionId)
                .orElseThrow(() -> new IllegalArgumentException("Student invoice was not found"));
            if (attempt.getStatus() == StudentInvoicePaymentAttemptStatus.PAID) {
                if (!transaction.transactionId().equals(attempt.getProviderTransactionId())) {
                    throw new IllegalArgumentException("A different transaction was already recorded for this payment");
                }
                return verificationResponse(attempt, invoice, "PAID");
            }

            if (!"successful".equals(transaction.status())) {
                if ("failed".equals(transaction.status())) {
                    if (attempt.getStatus() == StudentInvoicePaymentAttemptStatus.PENDING) {
                        attempt.markFailed(transaction.transactionId());
                    }
                    return verificationResponse(attempt, invoice, "FAILED");
                }
                return verificationResponse(attempt, invoice, "PENDING");
            }

            FinanceDtos.PaymentResponse receipt = finance.processProviderInvoicePayment(
                transaction.paymentReference(), "flutterwave:" + transaction.transactionId(),
                studentId, attempt.getInvoiceId(), transaction.currency(), transaction.amount(), "FLUTTERWAVE");
            attempt.markPaid(transaction.transactionId());
            Student student = students.findByIdAndInstitutionId(studentId, institutionId)
                .orElseThrow(() -> new IllegalArgumentException("Student not found for payment receipt"));
            BigDecimal appliedAmount = receipt.amount().subtract(receipt.unappliedAmount())
                .setScale(2, RoundingMode.HALF_UP);
            String unappliedNote = receipt.unappliedAmount().signum() > 0
                ? " Any unapplied amount of " + receipt.unappliedAmount().toPlainString() + " "
                    + receipt.currency() + " remains as credit for Finance to reconcile."
                : "";
            notifications.queueSystemEmail(institutionId, student.getAccountId(), student.getEmail(),
                "Flutterwave payment receipt for invoice " + invoice.getInvoiceNumber(),
                "Hello " + fullName(student) + ", your Flutterwave payment of "
                    + transaction.amount().toPlainString() + " " + transaction.currency()
                    + " has been verified for invoice " + invoice.getInvoiceNumber()
                    + ". Payment reference: " + transaction.paymentReference()
                    + ". Amount applied to the invoice: " + appliedAmount.toPlainString() + " "
                    + transaction.currency() + "." + unappliedNote);
            return verificationResponse(attempt, invoice, "PAID");
        } finally {
            if (previousInstitutionId == null) TenantContext.clear();
            else TenantContext.setInstitutionId(previousInstitutionId);
        }
    }

    private FinanceDtos.StudentInvoicePaymentVerificationResponse verificationResponse(
        StudentInvoicePaymentAttempt attempt, Invoice invoice, String status) {
        return new FinanceDtos.StudentInvoicePaymentVerificationResponse(
            attempt.getPaymentReference(), status, invoice.getInvoiceNumber(), invoice.getCurrency(),
            attempt.getAmount());
    }

    private FinanceDtos.StudentInvoiceCheckoutResponse checkoutResponse(StudentInvoicePaymentAttempt attempt) {
        return new FinanceDtos.StudentInvoiceCheckoutResponse(attempt.getCheckoutUrl(),
            attempt.getPaymentReference(), attempt.getAmount(), attempt.getCurrency(), attempt.getExpiresAt());
    }

    private String callbackUrl() {
        try {
            URI base = URI.create(frontendBaseUrl.trim());
            if (!("http".equalsIgnoreCase(base.getScheme()) || "https".equalsIgnoreCase(base.getScheme()))
                || base.getHost() == null || base.getUserInfo() != null) {
                throw new IllegalArgumentException();
            }
            return base.resolve("/student/finance").toString();
        } catch (IllegalArgumentException exception) {
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR,
                "The student finance payment return URL is invalid");
        }
    }

    private String fullName(Student student) {
        return String.join(" ", student.getFirstName(),
            student.getMiddleName() == null ? "" : student.getMiddleName(), student.getLastName())
            .replaceAll("\\s+", " ").trim();
    }
}
