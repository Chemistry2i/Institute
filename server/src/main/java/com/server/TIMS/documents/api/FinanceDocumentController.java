package com.server.TIMS.documents.api;

import com.server.TIMS.documents.application.FinanceDocumentGenerationService;
import com.server.TIMS.documents.domain.IssuedDocument;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.util.UUID;

@RestController
@RequestMapping("/documents/finance-docs")
public class FinanceDocumentController {
    private final FinanceDocumentGenerationService service;

    public FinanceDocumentController(FinanceDocumentGenerationService service) { this.service = service; }

    public record IssuedFinanceDocumentResponse(UUID id, String reference, String studentNumber, String studentName,
                                                Instant issuedAt, String status, String storageUrl, String sha256Hash) {}
    private IssuedFinanceDocumentResponse toResponse(IssuedDocument d) {
        return new IssuedFinanceDocumentResponse(d.getId(), d.getReference(), d.getStudentNumber(), d.getStudentName(),
            d.getIssuedAt(), d.getStatus(), d.getStorageUrl(), d.getSha256Hash());
    }

    @PostMapping("/fee-assessments/{id}/generate") @PreAuthorize("isAuthenticated()")
    public IssuedFinanceDocumentResponse feeAssessment(@PathVariable UUID id) {
        return toResponse(service.generateFeeAssessmentDocument(id));
    }
    @PostMapping("/payment-receipts/{id}/generate") @PreAuthorize("isAuthenticated()")
    public IssuedFinanceDocumentResponse paymentReceipt(@PathVariable UUID id) {
        return toResponse(service.generatePaymentReceiptDocument(id));
    }
    @PostMapping("/financial-statements/students/{studentId}/generate") @PreAuthorize("isAuthenticated()")
    public IssuedFinanceDocumentResponse financialStatement(@PathVariable UUID studentId) {
        return toResponse(service.generateFinancialStatementDocument(studentId));
    }
    @PostMapping("/application-acknowledgements/{applicationId}/generate") @PreAuthorize("isAuthenticated()")
    public IssuedFinanceDocumentResponse applicationAcknowledgement(@PathVariable UUID applicationId) {
        return toResponse(service.generateApplicationAcknowledgementDocument(applicationId));
    }
    @PostMapping("/examination-permits/{id}/generate") @PreAuthorize("isAuthenticated()")
    public IssuedFinanceDocumentResponse examinationPermit(@PathVariable UUID id) {
        return toResponse(service.generateExaminationPermitDocument(id));
    }
    @PostMapping("/registration-confirmations/{id}/generate") @PreAuthorize("isAuthenticated()")
    public IssuedFinanceDocumentResponse registrationConfirmation(@PathVariable UUID id) {
        return toResponse(service.generateRegistrationConfirmationDocument(id));
    }
    @PostMapping("/student-invoices/{id}/generate") @PreAuthorize("isAuthenticated()")
    public IssuedFinanceDocumentResponse studentInvoice(@PathVariable UUID id) {
        return toResponse(service.generateStudentInvoiceDocument(id));
    }
}
