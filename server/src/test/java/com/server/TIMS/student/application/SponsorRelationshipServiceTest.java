package com.server.TIMS.student.application;

import com.server.TIMS.audit.application.AuditService;
import com.server.TIMS.finance.api.FinanceDtos;
import com.server.TIMS.identity.repository.UserAccountRepository;
import com.server.TIMS.notifications.application.NotificationService;
import com.server.TIMS.registration.api.RegistrationDtos;
import com.server.TIMS.security.TenantContext;
import com.server.TIMS.security.TenantUserDetails;
import com.server.TIMS.student.api.SponsorRelationshipDtos;
import com.server.TIMS.student.api.StudentAcademicDtos;
import com.server.TIMS.student.domain.SponsorConsentStatus;
import com.server.TIMS.student.domain.SponsorRelationshipType;
import com.server.TIMS.student.domain.Student;
import com.server.TIMS.student.domain.StudentSponsorRelationship;
import com.server.TIMS.student.repository.StudentRepository;
import com.server.TIMS.student.repository.StudentSponsorRelationshipRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class SponsorRelationshipServiceTest {
    @AfterEach
    void clearSecurityContext() {
        TenantContext.clear();
        SecurityContextHolder.clearContext();
    }

    @Test
    void academicSummaryRequiresActiveSponsorConsent() {
        UUID institutionId = UUID.randomUUID();
        UUID sponsorId = UUID.randomUUID();
        UUID studentId = UUID.randomUUID();
        TenantContext.setInstitutionId(institutionId);
        authenticate(sponsorId, institutionId);

        StudentSponsorRelationship relationship = mock(StudentSponsorRelationship.class);
        when(relationship.getConsentStatus()).thenReturn(SponsorConsentStatus.PENDING);
        StudentSponsorRelationshipRepository relationships = mock(StudentSponsorRelationshipRepository.class);
        when(relationships.findByInstitutionIdAndStudentIdAndSponsorAccountId(institutionId, studentId, sponsorId))
            .thenReturn(Optional.of(relationship));
        StudentAcademicSelfService academic = mock(StudentAcademicSelfService.class);
        StudentFinanceSelfService finance = mock(StudentFinanceSelfService.class);
        SponsorRelationshipService service = service(mock(StudentRepository.class), relationships, academic, finance);

        assertThatThrownBy(() -> service.academicSummaryForCurrentSponsor(studentId))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessage("Consented sponsor relationship not found");
        verifyNoInteractions(academic, finance);
    }

    @Test
    void academicSummaryReturnsOnlyRecordsForTheAuthenticatedConsent() {
        UUID institutionId = UUID.randomUUID();
        UUID sponsorId = UUID.randomUUID();
        UUID studentId = UUID.randomUUID();
        TenantContext.setInstitutionId(institutionId);
        authenticate(sponsorId, institutionId);

        Instant consentedAt = Instant.parse("2026-11-20T10:15:30Z");
        StudentSponsorRelationship relationship = mock(StudentSponsorRelationship.class);
        when(relationship.getConsentStatus()).thenReturn(SponsorConsentStatus.CONSENTED);
        when(relationship.getRelationshipType()).thenReturn(SponsorRelationshipType.GUARDIAN);
        when(relationship.getConsentedAt()).thenReturn(consentedAt);
        StudentSponsorRelationshipRepository relationships = mock(StudentSponsorRelationshipRepository.class);
        when(relationships.findByInstitutionIdAndStudentIdAndSponsorAccountId(institutionId, studentId, sponsorId))
            .thenReturn(Optional.of(relationship));

        Student student = mock(Student.class);
        when(student.getId()).thenReturn(studentId);
        when(student.getStudentNumber()).thenReturn("26/CSC/001");
        when(student.getFirstName()).thenReturn("Amina");
        when(student.getLastName()).thenReturn("Nabirye");
        StudentRepository students = mock(StudentRepository.class);
        when(students.findByIdAndInstitutionId(studentId, institutionId)).thenReturn(Optional.of(student));

        List<RegistrationDtos.StudentHistoryResponse> registrations = List.of(
            new RegistrationDtos.StudentHistoryResponse(UUID.randomUUID(), "CSC201", "Data Structures", 4,
                "2026/27", "SEMESTER_ONE", com.server.TIMS.registration.domain.RegistrationStatus.REGISTERED));
        StudentAcademicDtos.TranscriptResponse transcript = new StudentAcademicDtos.TranscriptResponse(
            studentId, new BigDecimal("4.5"), new BigDecimal("4.5"), "ELIGIBLE_FOR_PROGRESSION", List.of());
        StudentAcademicSelfService academic = mock(StudentAcademicSelfService.class);
        when(academic.registrationHistoryForStudent(studentId)).thenReturn(registrations);
        when(academic.transcriptForStudent(studentId)).thenReturn(transcript);
        SponsorRelationshipService service = service(students, relationships, academic);

        SponsorRelationshipDtos.AcademicSummaryResponse response = service.academicSummaryForCurrentSponsor(studentId);

        assertThat(response.studentId()).isEqualTo(studentId);
        assertThat(response.studentNumber()).isEqualTo("26/CSC/001");
        assertThat(response.relationshipType()).isEqualTo(SponsorRelationshipType.GUARDIAN);
        assertThat(response.consentedAt()).isEqualTo(consentedAt);
        assertThat(response.registrationHistory()).isEqualTo(registrations);
        assertThat(response.transcript()).isSameAs(transcript);
        verify(relationships).findByInstitutionIdAndStudentIdAndSponsorAccountId(institutionId, studentId, sponsorId);
        verify(academic).registrationHistoryForStudent(studentId);
        verify(academic).transcriptForStudent(studentId);
    }

    @Test
    void financeSummaryRequiresActiveSponsorConsent() {
        UUID institutionId = UUID.randomUUID();
        UUID sponsorId = UUID.randomUUID();
        UUID studentId = UUID.randomUUID();
        TenantContext.setInstitutionId(institutionId);
        authenticate(sponsorId, institutionId);

        StudentSponsorRelationship relationship = mock(StudentSponsorRelationship.class);
        when(relationship.getConsentStatus()).thenReturn(SponsorConsentStatus.REVOKED);
        StudentSponsorRelationshipRepository relationships = mock(StudentSponsorRelationshipRepository.class);
        when(relationships.findByInstitutionIdAndStudentIdAndSponsorAccountId(institutionId, studentId, sponsorId))
            .thenReturn(Optional.of(relationship));
        StudentAcademicSelfService academic = mock(StudentAcademicSelfService.class);
        StudentFinanceSelfService finance = mock(StudentFinanceSelfService.class);
        SponsorRelationshipService service = service(
            mock(StudentRepository.class), relationships, academic, finance);

        assertThatThrownBy(() -> service.financeSummaryForCurrentSponsor(studentId, "UGX"))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessage("Consented sponsor relationship not found");
        verifyNoInteractions(finance);
    }

    @Test
    void financeSummaryReturnsStatementAndReceiptsForConsentedStudent() {
        UUID institutionId = UUID.randomUUID();
        UUID sponsorId = UUID.randomUUID();
        UUID studentId = UUID.randomUUID();
        TenantContext.setInstitutionId(institutionId);
        authenticate(sponsorId, institutionId);

        Instant consentedAt = Instant.parse("2026-11-20T10:15:30Z");
        StudentSponsorRelationship relationship = mock(StudentSponsorRelationship.class);
        when(relationship.getConsentStatus()).thenReturn(SponsorConsentStatus.CONSENTED);
        when(relationship.getRelationshipType()).thenReturn(SponsorRelationshipType.SPONSOR);
        when(relationship.getConsentedAt()).thenReturn(consentedAt);
        StudentSponsorRelationshipRepository relationships = mock(StudentSponsorRelationshipRepository.class);
        when(relationships.findByInstitutionIdAndStudentIdAndSponsorAccountId(institutionId, studentId, sponsorId))
            .thenReturn(Optional.of(relationship));

        Student student = mock(Student.class);
        when(student.getId()).thenReturn(studentId);
        when(student.getStudentNumber()).thenReturn("26/CSC/001");
        when(student.getFirstName()).thenReturn("Amina");
        when(student.getLastName()).thenReturn("Nabirye");
        StudentRepository students = mock(StudentRepository.class);
        when(students.findByIdAndInstitutionId(studentId, institutionId)).thenReturn(Optional.of(student));

        FinanceDtos.AccountStatement statement =
            new FinanceDtos.AccountStatement(studentId, "UGX", new BigDecimal("125000"), List.of());
        List<FinanceDtos.PaymentResponse> receipts = List.of(new FinanceDtos.PaymentResponse(
            UUID.randomUUID(), "PAY-100", studentId, "UGX", new BigDecimal("50000"), "CASH",
            BigDecimal.ZERO, false, LocalDateTime.parse("2026-11-20T10:00:00")));
        StudentFinanceSelfService finance = mock(StudentFinanceSelfService.class);
        when(finance.statementForStudent(studentId, "UGX")).thenReturn(statement);
        when(finance.receiptsForStudent(studentId)).thenReturn(receipts);
        SponsorRelationshipService service = service(students, relationships,
            mock(StudentAcademicSelfService.class), finance);

        SponsorRelationshipDtos.FinanceSummaryResponse response =
            service.financeSummaryForCurrentSponsor(studentId, "UGX");

        assertThat(response.studentId()).isEqualTo(studentId);
        assertThat(response.studentNumber()).isEqualTo("26/CSC/001");
        assertThat(response.relationshipType()).isEqualTo(SponsorRelationshipType.SPONSOR);
        assertThat(response.consentedAt()).isEqualTo(consentedAt);
        assertThat(response.statement()).isSameAs(statement);
        assertThat(response.receipts()).isEqualTo(receipts);
        verify(finance).statementForStudent(studentId, "UGX");
        verify(finance).receiptsForStudent(studentId);
    }

    @Test
    void sponsorshipLedgerRequiresActiveSponsorConsent() {
        UUID institutionId = UUID.randomUUID();
        UUID sponsorId = UUID.randomUUID();
        UUID studentId = UUID.randomUUID();
        TenantContext.setInstitutionId(institutionId);
        authenticate(sponsorId, institutionId);

        StudentSponsorRelationship relationship = mock(StudentSponsorRelationship.class);
        when(relationship.getConsentStatus()).thenReturn(SponsorConsentStatus.REVOKED);
        StudentSponsorRelationshipRepository relationships = mock(StudentSponsorRelationshipRepository.class);
        when(relationships.findByInstitutionIdAndStudentIdAndSponsorAccountId(institutionId, studentId, sponsorId))
            .thenReturn(Optional.of(relationship));
        StudentFinanceSelfService finance = mock(StudentFinanceSelfService.class);
        SponsorRelationshipService service = service(mock(StudentRepository.class), relationships,
            mock(StudentAcademicSelfService.class), finance);

        assertThatThrownBy(() -> service.sponsorshipLedgerForCurrentSponsor(studentId))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessage("Consented sponsor relationship not found");
        verifyNoInteractions(finance);
    }

    @Test
    void sponsorshipLedgerRequestsOnlyAuthenticatedSponsorsAttributedReceipts() {
        UUID institutionId = UUID.randomUUID();
        UUID sponsorId = UUID.randomUUID();
        UUID studentId = UUID.randomUUID();
        TenantContext.setInstitutionId(institutionId);
        authenticate(sponsorId, institutionId);

        Instant consentedAt = Instant.parse("2026-11-20T10:15:30Z");
        StudentSponsorRelationship relationship = mock(StudentSponsorRelationship.class);
        when(relationship.getConsentStatus()).thenReturn(SponsorConsentStatus.CONSENTED);
        when(relationship.getRelationshipType()).thenReturn(SponsorRelationshipType.SPONSOR);
        when(relationship.getConsentedAt()).thenReturn(consentedAt);
        StudentSponsorRelationshipRepository relationships = mock(StudentSponsorRelationshipRepository.class);
        when(relationships.findByInstitutionIdAndStudentIdAndSponsorAccountId(institutionId, studentId, sponsorId))
            .thenReturn(Optional.of(relationship));
        Student student = mock(Student.class);
        when(student.getId()).thenReturn(studentId);
        when(student.getStudentNumber()).thenReturn("26/CSC/001");
        when(student.getFirstName()).thenReturn("Amina");
        when(student.getLastName()).thenReturn("Nabirye");
        StudentRepository students = mock(StudentRepository.class);
        when(students.findByIdAndInstitutionId(studentId, institutionId)).thenReturn(Optional.of(student));
        List<FinanceDtos.PaymentResponse> contributions = List.of(new FinanceDtos.PaymentResponse(
            UUID.randomUUID(), "SPONSOR-100", studentId, "UGX", new BigDecimal("50000"), "BANK_TRANSFER",
            BigDecimal.ZERO, false, LocalDateTime.parse("2026-11-20T10:00:00")));
        StudentFinanceSelfService finance = mock(StudentFinanceSelfService.class);
        when(finance.sponsorReceiptsForStudent(studentId, sponsorId)).thenReturn(contributions);
        SponsorRelationshipService service = service(students, relationships,
            mock(StudentAcademicSelfService.class), finance);

        SponsorRelationshipDtos.SponsorshipLedgerResponse response =
            service.sponsorshipLedgerForCurrentSponsor(studentId);

        assertThat(response.studentId()).isEqualTo(studentId);
        assertThat(response.consentedAt()).isEqualTo(consentedAt);
        assertThat(response.contributions()).isEqualTo(contributions);
        verify(finance).sponsorReceiptsForStudent(studentId, sponsorId);
    }

    private SponsorRelationshipService service(StudentRepository students,
                                               StudentSponsorRelationshipRepository relationships,
                                               StudentAcademicSelfService academic) {
        return service(students, relationships, academic, mock(StudentFinanceSelfService.class));
    }

    private SponsorRelationshipService service(StudentRepository students,
                                               StudentSponsorRelationshipRepository relationships,
                                               StudentAcademicSelfService academic,
                                               StudentFinanceSelfService finance) {
        return new SponsorRelationshipService(students, relationships,
            mock(UserAccountRepository.class), mock(AuditService.class), academic, finance,
            mock(NotificationService.class));
    }

    private void authenticate(UUID userId, UUID institutionId) {
        TenantUserDetails principal = new TenantUserDetails(userId, institutionId, "sponsor@example.test",
            "password", true, List.of());
        SecurityContextHolder.getContext().setAuthentication(
            new UsernamePasswordAuthenticationToken(principal, null, principal.getAuthorities()));
    }
}
