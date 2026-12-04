package com.server.TIMS.student.application;

import com.server.TIMS.audit.application.AuditService;
import com.server.TIMS.documents.application.DocumentGenerationService;
import com.server.TIMS.security.TenantContext;
import com.server.TIMS.identity.repository.UserAccountRepository;
import com.server.TIMS.institution.repository.InstitutionRepository;
import com.server.TIMS.student.api.StudentDigitalIdCardDtos;
import com.server.TIMS.student.domain.Student;
import com.server.TIMS.student.domain.StudentDigitalIdCard;
import com.server.TIMS.student.repository.StudentDigitalIdCardRepository;
import com.server.TIMS.student.repository.StudentRepository;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.UUID;

@Service
public class StudentDigitalIdCardService {
    private final StudentRepository students;
    private final StudentDigitalIdCardRepository cards;
    private final UserAccountRepository users;
    private final AuditService audit;
    private final DocumentGenerationService documentGeneration;
    private final InstitutionRepository institutions;

    public StudentDigitalIdCardService(StudentRepository students, StudentDigitalIdCardRepository cards,
                                       UserAccountRepository users, AuditService audit,
                                       DocumentGenerationService documentGeneration,
                                       InstitutionRepository institutions) {
        this.students = students;
        this.cards = cards;
        this.users = users;
        this.audit = audit;
        this.documentGeneration = documentGeneration;
        this.institutions = institutions;
    }

    @Transactional
    public StudentDigitalIdCardDtos.Response currentCard() {
        UUID institutionId = TenantContext.requireInstitutionId();
        Student student = currentStudent(institutionId);
        StudentDigitalIdCard card = cards.findFirstByInstitutionIdAndStudentIdAndStatusOrderByIssuedAtDesc(
            institutionId, student.getId(), "ACTIVE").orElseGet(() -> issue(student, institutionId, null));
        return response(card, student);
    }

    @Transactional
    public StudentDigitalIdCardDtos.Response reportLostAndReplace() {
        UUID institutionId = TenantContext.requireInstitutionId();
        Student student = currentStudent(institutionId);
        StudentDigitalIdCard previous = cards.findFirstByInstitutionIdAndStudentIdAndStatusOrderByIssuedAtDesc(
            institutionId, student.getId(), "ACTIVE")
            .orElseThrow(() -> new IllegalArgumentException("There is no active card to replace"));
        previous.reportLost();
        StudentDigitalIdCard replacement = issue(student, institutionId, previous.getId());
        audit.record(student.getAccountId(), "STUDENT_ID_CARD_REPLACED", "STUDENT_ID_CARD",
            replacement.getId().toString(), "Replaced lost card " + previous.getCardNumber());
        return response(replacement, student);
    }

    @Transactional
    public byte[] currentCardPdf() {
        var cardResponse = currentCard();
        var institution = institutions.findById(TenantContext.requireInstitutionId()).orElse(null);
        return documentGeneration.renderPlainInstitutionalPdf(
            institution == null ? "Institution" : institution.getName(),
            institution == null ? null : institution.getAddress(), "Student Services",
            "Student Identity Card", cardResponse.cardNumber(), java.util.List.of(
                cardResponse.firstName() + " " + cardResponse.lastName(),
                "Student number: " + cardResponse.studentNumber(),
                "Programme identifier: " + cardResponse.programmeId(),
                "Valid from: " + cardResponse.validFrom(),
                "Valid until: " + cardResponse.validUntil(),
                "Barcode value: " + cardResponse.barcodeValue(),
                "QR verification payload: " + cardResponse.qrPayload()),
            null, "Verify card at the institution's student identity service.");
    }

    private StudentDigitalIdCard issue(Student student, UUID institutionId, UUID replaces) {
        String randomCode = UUID.randomUUID().toString().replace("-", "").toUpperCase();
        StudentDigitalIdCard card = new StudentDigitalIdCard(student.getId(),
            "ID-" + student.getStudentNumber() + "-" + LocalDate.now().getYear() + "-" + randomCode.substring(0, 6),
            randomCode, LocalDate.now(), LocalDate.now().plusYears(1), replaces);
        card.assignInstitutionId(institutionId);
        return cards.save(card);
    }

    private StudentDigitalIdCardDtos.Response response(StudentDigitalIdCard card, Student student) {
        return new StudentDigitalIdCardDtos.Response(card.getId(), card.getCardNumber(),
            card.getVerificationCode(), card.getVerificationCode(), card.getVersionNumber(), card.getStatus(),
            card.getValidFrom(), card.getValidUntil(), student.getId(), student.getStudentNumber(),
            student.getFirstName(), student.getLastName(), student.getProgrammeId(), card.getIssuedAt(),
            card.getReplacementOf());
    }

    private Student currentStudent(UUID institutionId) {
        var authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || authentication.getName() == null) {
            throw new IllegalArgumentException("Authentication required");
        }
        var user = users.findByEmailIgnoreCaseAndInstitutionId(authentication.getName(), institutionId)
            .orElseThrow(() -> new IllegalArgumentException("User account not found"));
        return students.findByEmailIgnoreCaseAndInstitutionId(user.getEmail(), institutionId)
            .orElseThrow(() -> new IllegalArgumentException("Student profile not found"));
    }
}
