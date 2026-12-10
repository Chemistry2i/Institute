package com.server.TIMS.admissions.domain;

import com.server.TIMS.academic.domain.Programme;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class AdmissionTenantOwnershipTest {
    @Test
    void applicationRemainsPendingUntilItsApplicationFeeIsVerified() {
        AdmissionApplication application = new AdmissionApplication(
            "APP-2026-002", "token-hash", "Alex", null, "Doe", "alex@example.org", "+256700000000",
            LocalDate.of(2000, 1, 1), "OTHER", "Ugandan", null, "Kampala", "Pat", null, "Doe",
            "Parent", "+256700000001", null, "Previous School", "A-Level", 2024, "August 2026", "DAY");
        application.setApplicationFee(new BigDecimal("25000.00"), "UGX");

        assertThat(application.getStage()).isEqualTo(AdmissionStage.PENDING_PAYMENT);
        assertThat(application.isApplicationFeeVerified()).isFalse();

        application.verifyApplicationFee();

        assertThat(application.isApplicationFeeVerified()).isTrue();
        assertThat(application.getStage()).isEqualTo(AdmissionStage.SUBMITTED);
        assertThat(application.getApplicationFeeAmount()).isEqualByComparingTo("25000.00");
        assertThat(application.getApplicationFeeCurrency()).isEqualTo("UGX");
    }

    @Test
    void feeFreeApplicationsCanBeSubmittedImmediately() {
        AdmissionApplication application = new AdmissionApplication(
            "APP-2026-003", "token-hash", "Alex", null, "Doe", "alex@example.org", "+256700000000",
            LocalDate.of(2000, 1, 1), "OTHER", "Ugandan", null, "Kampala", "Pat", null, "Doe",
            "Parent", "+256700000001", null, "Previous School", "A-Level", 2024, "August 2026", "DAY");
        application.setApplicationFee(BigDecimal.ZERO, "UGX");

        application.verifyApplicationFee();

        assertThat(application.isApplicationFeeVerified()).isTrue();
        assertThat(application.getStage()).isEqualTo(AdmissionStage.SUBMITTED);
    }

    @Test
    void admissionChildrenInheritTheParentInstitution() {
        UUID institutionId = UUID.randomUUID();
        Programme programme = new Programme("SCI", "Science", "Faculty of Science", 3, 120);
        programme.assignInstitutionId(institutionId);
        AdmissionApplication application = new AdmissionApplication(
            "APP-2026-001", "token-hash", "Alex", null, "Doe", "alex@example.org", "+256700000000",
            LocalDate.of(2000, 1, 1), "OTHER", "Ugandan", null, "Kampala", "Pat", null, "Doe",
            "Parent", "+256700000001", null, "Previous School", "A-Level", 2024, "August 2026", "DAY");
        application.assignInstitutionId(institutionId);
        application.addChoice(programme, 1);
        application.addAcademicResult("Mathematics", "A", "UCE");
        application.addDocument("Transcript", true);
        application.record("Application submitted", "APPLICANT", null);

        assertThat(application.getChoices()).allMatch(choice -> institutionId.equals(choice.getInstitutionId()));
        assertThat(application.getAcademicResults()).allMatch(result -> institutionId.equals(result.getInstitutionId()));
        assertThat(application.getDocuments()).allMatch(document -> institutionId.equals(document.getInstitutionId()));
        assertThat(application.getHistory()).allMatch(entry -> institutionId.equals(entry.getInstitutionId()));
    }

    @Test
    void intakeCapacitiesInheritTheIntakeInstitution() {
        UUID institutionId = UUID.randomUUID();
        Programme programme = new Programme("SCI", "Science", "Faculty of Science", 3, 120);
        programme.assignInstitutionId(institutionId);
        AdmissionIntake intake = new AdmissionIntake("August 2026", LocalDate.of(2026, 8, 1),
            LocalDate.of(2026, 9, 1), true);
        intake.assignInstitutionId(institutionId);
        intake.addProgrammeCapacity(programme, 100);

        assertThat(intake.getProgrammeCapacities()).allMatch(capacity -> institutionId.equals(capacity.getInstitutionId()));
    }
}
