package com.server.TIMS.admissions.repository;

import com.server.TIMS.admissions.domain.AdmissionApplication;
import com.server.TIMS.admissions.domain.AdmissionDocument;
import com.server.TIMS.admissions.domain.AdmissionDocumentStatus;
import com.server.TIMS.academic.domain.Programme;
import com.server.TIMS.academic.repository.ProgrammeRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.data.domain.PageRequest;

import java.time.LocalDate;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
class AdmissionApplicationTenantRepositoryTest {
    @Autowired
    private AdmissionApplicationRepository applications;
    @Autowired
    private AdmissionDocumentRepository documents;
    @Autowired
    private ProgrammeRepository programmes;

    @Test
    void lookupAndSearchOnlyReturnApplicationsForTheRequestedInstitution() {
        UUID firstInstitutionId = UUID.randomUUID();
        UUID secondInstitutionId = UUID.randomUUID();
        AdmissionApplication firstApplication = application("APP-2026-001", "Alex", firstInstitutionId);
        AdmissionApplication secondApplication = application("APP-2026-002", "Alex", secondInstitutionId);
        Programme firstProgramme = new Programme("P001", "Computing", "Computing", 4, 120);
        firstProgramme.assignInstitutionId(firstInstitutionId);
        programmes.saveAndFlush(firstProgramme);
        firstApplication.addChoice(firstProgramme, 1);
        applications.saveAndFlush(firstApplication);
        applications.saveAndFlush(secondApplication);

        assertThat(applications.findByIdAndInstitutionId(secondApplication.getId(), firstInstitutionId))
            .isEmpty();
        assertThat(applications.search(firstInstitutionId, "Alex", null, null, null, null,
            AdmissionDocumentStatus.VERIFIED, PageRequest.of(0, 10)).getContent())
            .extracting(AdmissionApplication::getId)
            .containsExactly(firstApplication.getId());
    }

    @Test
    void documentLookupMatchesItsApplicationRelationship() {
        UUID institutionId = UUID.randomUUID();
        AdmissionApplication application = application("APP-2026-003", "Jordan", institutionId);
        AdmissionApplication otherApplication = application("APP-2026-004", "Taylor", institutionId);
        AdmissionDocument document = application.addDocument("Transcript", true);
        applications.saveAndFlush(application);
        applications.saveAndFlush(otherApplication);

        assertThat(documents.findByIdAndApplicationId(document.getId(), application.getId()))
            .contains(document);
        assertThat(documents.findByIdAndApplicationId(document.getId(), otherApplication.getId()))
            .isEmpty();
    }

    private AdmissionApplication application(String reference, String firstName, UUID institutionId) {
        AdmissionApplication application = new AdmissionApplication(
            reference, "token-hash", firstName, null, "Doe", reference + "@example.org", "+256700000000",
            LocalDate.of(2000, 1, 1), "OTHER", "Ugandan", null, "Kampala", "Pat", null, "Doe",
            "Parent", "+256700000001", null, "Previous School", "A-Level", 2024, "August 2026", "DAY");
        application.assignInstitutionId(institutionId);
        return application;
    }
}
