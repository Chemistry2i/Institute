package com.server.TIMS.documents.application;

import com.server.TIMS.admissions.domain.AdmissionApplication;
import com.server.TIMS.admissions.repository.AdmissionApplicationRepository;
import com.server.TIMS.audit.application.AuditService;
import com.server.TIMS.documents.domain.DocumentTemplate;
import com.server.TIMS.documents.domain.IssuedDocument;
import com.server.TIMS.documents.repository.DocumentTemplateRepository;
import com.server.TIMS.documents.repository.IssuedDocumentRepository;
import com.server.TIMS.finance.domain.Invoice;
import com.server.TIMS.finance.domain.PaymentReceipt;
import com.server.TIMS.finance.repository.InvoiceRepository;
import com.server.TIMS.finance.repository.PaymentReceiptRepository;
import com.server.TIMS.identity.domain.UserAccount;
import com.server.TIMS.identity.repository.UserAccountRepository;
import com.server.TIMS.lifecycle.domain.ExaminationPermit;
import com.server.TIMS.lifecycle.domain.StudentFeeAssessment;
import com.server.TIMS.lifecycle.domain.StudentSemesterRegistration;
import com.server.TIMS.lifecycle.repository.ExaminationPermitRepository;
import com.server.TIMS.lifecycle.repository.StudentFeeAssessmentRepository;
import com.server.TIMS.lifecycle.repository.StudentSemesterRegistrationRepository;
import com.server.TIMS.security.TenantContext;
import com.server.TIMS.student.domain.Student;
import com.server.TIMS.student.repository.StudentRepository;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Generates the CHECK2 section 9.1 document types that had no generation path:
 * fee assessment, payment receipt, financial statement, application
 * acknowledgement and examination permit documents, via the issued-document
 * (template + QR + integrity hash) pipeline.
 */
@Service
public class FinanceDocumentGenerationService {
    private final DocumentTemplateRepository templates;
    private final IssuedDocumentRepository issuedDocuments;
    private final DocumentGenerationService generation;
    private final DocumentStorageService documentStorage;
    private final QrCodeRenderingService qrCodeRendering;
    private final DocumentIntegrityService integrity;
    private final StudentFeeAssessmentRepository assessments;
    private final PaymentReceiptRepository receipts;
    private final ExaminationPermitRepository permits;
    private final AdmissionApplicationRepository applications;
    private final StudentRepository students;
    private final InvoiceRepository invoices;
    private final UserAccountRepository users;
    private final AuditService audit;
    private StudentSemesterRegistrationRepository semesterRegistrations;

    @org.springframework.beans.factory.annotation.Autowired(required = false)
    public void setSemesterRegistrations(StudentSemesterRegistrationRepository semesterRegistrations) {
        this.semesterRegistrations = semesterRegistrations;
    }

    public FinanceDocumentGenerationService(DocumentTemplateRepository templates, IssuedDocumentRepository issuedDocuments,
                                            DocumentGenerationService generation, DocumentStorageService documentStorage,
                                            QrCodeRenderingService qrCodeRendering, DocumentIntegrityService integrity,
                                            StudentFeeAssessmentRepository assessments, PaymentReceiptRepository receipts,
                                            ExaminationPermitRepository permits, AdmissionApplicationRepository applications,
                                            StudentRepository students, InvoiceRepository invoices,
                                            UserAccountRepository users, AuditService audit) {
        this.templates = templates; this.issuedDocuments = issuedDocuments; this.generation = generation;
        this.documentStorage = documentStorage; this.qrCodeRendering = qrCodeRendering; this.integrity = integrity;
        this.assessments = assessments; this.receipts = receipts; this.permits = permits; this.applications = applications;
        this.students = students; this.invoices = invoices; this.users = users; this.audit = audit;
    }

    private UUID inst() { return TenantContext.requireInstitutionId(); }
    private UUID actor() {
        var auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated()) return null;
        return users.findByEmailIgnoreCaseAndInstitutionId(auth.getName(), inst()).map(UserAccount::getId).orElse(null);
    }
    private Student requireStudent(UUID studentId) {
        return students.findByIdAndInstitutionId(studentId, inst())
            .orElseThrow(() -> new IllegalArgumentException("Student not found"));
    }
    private DocumentTemplate publishedTemplate(String key) {
        return templates.findFirstByInstitutionIdAndTemplateKeyAndStatusOrderByVersionDesc(inst(), key, "PUBLISHED")
            .orElseThrow(() -> new IllegalArgumentException("No published document template configured for " + key));
    }
    private String money(BigDecimal value) { return value == null ? "0" : value.toPlainString(); }

    private IssuedDocument issue(String templateKey, Student student, String referencePrefix,
                                 Map<String, String> variables) {
        DocumentTemplate template = publishedTemplate(templateKey);
        String studentName = student.getFirstName() + " " + student.getLastName();
        String reference = referencePrefix + "-" + UUID.randomUUID().toString().toUpperCase(java.util.Locale.ROOT);
        IssuedDocument issued = new IssuedDocument(reference, template.getId(), student.getId(),
            student.getStudentNumber(), studentName, actor(), template, null);
        issued.assignInstitutionId(inst());
        issuedDocuments.save(issued);
        Map<String, String> vars = new LinkedHashMap<>(variables);
        vars.putIfAbsent("studentName", studentName);
        vars.putIfAbsent("studentNumber", student.getStudentNumber());
        vars.putIfAbsent("issuedDate", LocalDate.now().toString());
        vars.putIfAbsent("documentReference", reference);
        byte[] verificationQr = qrCodeRendering.qrPng("/verify/official/" + reference, 180);
        byte[] pdf = generation.renderPdfWithVariables(template, reference, vars, verificationQr);
        DocumentStorageService.StoredDocument stored = documentStorage.storePdf(reference + ".pdf", pdf);
        issued.attachFile(stored.key(), stored.secureUrl(), stored.publicId(), stored.resourceType(),
            stored.format(), stored.version(), integrity.sha256(pdf), stored.size());
        issuedDocuments.save(issued);
        audit.record(actor(), "ISSUE", "OFFICIAL_DOCUMENT", issued.getId().toString(),
            "Issued " + templateKey + " document " + reference + " to " + student.getStudentNumber());
        return issued;
    }

    @Transactional
    public IssuedDocument generateFeeAssessmentDocument(UUID assessmentId) {
        StudentFeeAssessment a = assessments.findByIdAndInstitutionId(assessmentId, inst())
            .orElseThrow(() -> new IllegalArgumentException("Fee assessment not found"));
        Student student = requireStudent(a.getStudentId());
        Map<String, String> vars = Map.ofEntries(
            Map.entry("tuitionAmount", money(a.getTuitionAmount())),
            Map.entry("compulsoryAmount", money(a.getCompulsoryAmount())),
            Map.entry("optionalAmount", money(a.getOptionalAmount())),
            Map.entry("previousBalance", money(a.getPreviousBalance())),
            Map.entry("discountOrScholarship", money(a.getDiscountOrScholarship())),
            Map.entry("totalAssessed", money(a.getTotalAssessed())),
            Map.entry("currency", a.getCurrency()),
            Map.entry("status", a.getStatus()),
            Map.entry("yearOfStudy", String.valueOf(a.getYearOfStudy())),
            Map.entry("academicPeriodId", String.valueOf(a.getAcademicPeriodId())));
        return issue("FEE_ASSESSMENT", student, "FEEASSESS", vars);
    }

    @Transactional
    public IssuedDocument generatePaymentReceiptDocument(UUID receiptId) {
        PaymentReceipt receipt = receipts.findByIdAndInstitutionId(receiptId, inst())
            .orElseThrow(() -> new IllegalArgumentException("Payment receipt not found"));
        Student student = requireStudent(receipt.getStudentId());
        Map<String, String> vars = Map.ofEntries(
            Map.entry("paymentReference", receipt.getPaymentReference()),
            Map.entry("amount", money(receipt.getAmount())),
            Map.entry("currency", receipt.getCurrency()),
            Map.entry("paymentMethod", receipt.getPaymentMethod()),
            Map.entry("receivedAt", String.valueOf(receipt.getReceivedAt())),
            Map.entry("reversed", String.valueOf(receipt.isReversed())));
        return issue("PAYMENT_RECEIPT", student, "PAYRCPT", vars);
    }

    @Transactional
    public IssuedDocument generateFinancialStatementDocument(UUID studentId) {
        Student student = requireStudent(studentId);
        BigDecimal totalAssessed = assessments.findAllByInstitutionIdAndStudentIdOrderByAssessedAtDesc(inst(), studentId).stream()
            .map(StudentFeeAssessment::getTotalAssessed).reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal totalInvoiced = invoices.findAllByInstitutionIdAndStudentId(inst(), studentId).stream()
            .map(inv -> inv.getTotalAmount() == null ? BigDecimal.ZERO : inv.getTotalAmount())
            .reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal totalPaid = receipts.findAllByInstitutionIdAndStudentId(inst(), studentId).stream()
            .filter(r -> !r.isReversed())
            .map(PaymentReceipt::getAmount).reduce(BigDecimal.ZERO, BigDecimal::add);
        Map<String, String> vars = Map.ofEntries(
            Map.entry("totalAssessed", money(totalAssessed)),
            Map.entry("totalInvoiced", money(totalInvoiced)),
            Map.entry("totalPaid", money(totalPaid)),
            Map.entry("outstandingBalance", money(totalInvoiced.subtract(totalPaid))),
            Map.entry("issuedDate", LocalDate.now().toString()));
        return issue("FINANCIAL_STATEMENT", student, "FINSTMT", vars);
    }

    @Transactional
    public IssuedDocument generateApplicationAcknowledgementDocument(UUID applicationId) {
        AdmissionApplication application = applications.findByIdAndInstitutionId(applicationId, inst())
            .orElseThrow(() -> new IllegalArgumentException("Admission application not found"));
        DocumentTemplate template = publishedTemplate("APPLICATION_FORM");
        String applicantName = application.getFirstName() + " " + application.getLastName();
        String reference = "APPACK-" + UUID.randomUUID().toString().toUpperCase(java.util.Locale.ROOT);
        IssuedDocument issued = new IssuedDocument(reference, template.getId(), application.getReference(),
            applicantName, application.getIntake(), actor(), template, null);
        issued.assignInstitutionId(inst());
        issuedDocuments.save(issued);
        Map<String, String> vars = Map.of(
            "studentName", applicantName,
            "studentNumber", application.getReference(),
            "issuedDate", LocalDate.now().toString(),
            "documentReference", reference,
            "applicationReference", application.getReference(),
            "intake", application.getIntake() == null ? "" : application.getIntake(),
            "stage", String.valueOf(application.getStage()),
            "submittedAt", String.valueOf(application.getCreatedAt()));
        byte[] verificationQr = qrCodeRendering.qrPng("/verify/official/" + reference, 180);
        byte[] pdf = generation.renderPdfWithVariables(template, reference, vars, verificationQr);
        DocumentStorageService.StoredDocument stored = documentStorage.storePdf(reference + ".pdf", pdf);
        issued.attachFile(stored.key(), stored.secureUrl(), stored.publicId(), stored.resourceType(),
            stored.format(), stored.version(), integrity.sha256(pdf), stored.size());
        issuedDocuments.save(issued);
        audit.record(actor(), "ISSUE", "OFFICIAL_DOCUMENT", issued.getId().toString(),
            "Issued APPLICATION_FORM acknowledgement " + reference + " for " + application.getReference());
        return issued;
    }

    @Transactional
    public IssuedDocument generateExaminationPermitDocument(UUID permitId) {
        ExaminationPermit permit = permits.findByIdAndInstitutionId(permitId, inst())
            .orElseThrow(() -> new IllegalArgumentException("Examination permit not found"));
        Student student = requireStudent(permit.getStudentId());
        Map<String, String> vars = Map.ofEntries(
            Map.entry("permitNumber", permit.getPermitNumber() == null ? "" : permit.getPermitNumber()),
            Map.entry("verificationCode", permit.getVerificationCode() == null ? "" : permit.getVerificationCode()),
            Map.entry("eligibilityStatus", permit.getEligibilityStatus() == null ? "" : permit.getEligibilityStatus()),
            Map.entry("academicStatus", permit.getAcademicStatus() == null ? "" : permit.getAcademicStatus()),
            Map.entry("financialStatus", permit.getFinancialStatus() == null ? "" : permit.getFinancialStatus()),
            Map.entry("courseCodes", permit.getCourseCodesCsv() == null ? "" : permit.getCourseCodesCsv()),
            Map.entry("examinationSessionId", String.valueOf(permit.getSessionId())),
            Map.entry("academicPeriodId", String.valueOf(permit.getAcademicPeriodId())));
        return issue("EXAMINATION_PERMIT", student, "EXAMPERMIT", vars);
    }

    @Transactional
    public IssuedDocument generateRegistrationConfirmationDocument(UUID registrationId) {
        if (semesterRegistrations == null) {
            throw new IllegalStateException("Semester registration repository unavailable");
        }
        StudentSemesterRegistration reg = semesterRegistrations.findByIdAndInstitutionId(registrationId, inst())
            .orElseThrow(() -> new IllegalArgumentException("Semester registration not found"));
        Student student = requireStudent(reg.getStudentId());
        Map<String, String> vars = Map.ofEntries(
            Map.entry("confirmationReference", reg.getConfirmationReference() == null ? "" : reg.getConfirmationReference()),
            Map.entry("academicPeriodId", String.valueOf(reg.getAcademicPeriodId())),
            Map.entry("programmeId", String.valueOf(reg.getProgrammeId())),
            Map.entry("yearOfStudy", String.valueOf(reg.getYearOfStudy())),
            Map.entry("financialStatus", reg.getFinancialStatus() == null ? "" : reg.getFinancialStatus()),
            Map.entry("status", reg.getStatus() == null ? "" : reg.getStatus()),
            Map.entry("registeredAt", String.valueOf(reg.getRegisteredAt())));
        return issue("REGISTRATION_CONFIRMATION", student, "REGCONF", vars);
    }

    @Transactional
    public IssuedDocument generateStudentInvoiceDocument(UUID invoiceId) {
        Invoice invoice = invoices.findByIdAndInstitutionId(invoiceId, inst())
            .orElseThrow(() -> new IllegalArgumentException("Student invoice not found"));
        Student student = requireStudent(invoice.getStudentId());
        Map<String, String> vars = Map.ofEntries(
            Map.entry("invoiceNumber", invoice.getInvoiceNumber() == null ? "" : invoice.getInvoiceNumber()),
            Map.entry("totalAssessed", money(invoice.getTotalAmount())),
            Map.entry("totalInvoiced", money(invoice.getTotalAmount())),
            Map.entry("currency", invoice.getCurrency() == null ? "UGX" : invoice.getCurrency()),
            Map.entry("dueOn", String.valueOf(invoice.getDueOn())),
            Map.entry("status", String.valueOf(invoice.getStatus())));
        return issue("FEE_ASSESSMENT", student, "INV", vars);
    }
}
