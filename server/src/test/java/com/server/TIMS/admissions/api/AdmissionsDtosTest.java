package com.server.TIMS.admissions.api;

import jakarta.validation.Validation;
import jakarta.validation.Validator;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import java.util.stream.IntStream;

import static org.assertj.core.api.Assertions.assertThat;

class AdmissionsDtosTest {
    private final Validator validator = Validation.buildDefaultValidatorFactory().getValidator();

    @Test
    void acceptsSixProgrammeChoices() {
        assertThat(validator.validate(submissionWithChoices(6))).isEmpty();
    }

    @Test
    void rejectsMoreThanSixProgrammeChoices() {
        assertThat(validator.validate(submissionWithChoices(7)))
            .anyMatch(violation -> violation.getPropertyPath().toString().equals("programmeChoices"));
    }

    @Test
    void acceptsSeparateUceAndUaceEducationRecords() {
        assertThat(validator.validate(submissionWithEducationRecords(List.of(
            educationRecord("UCE"), educationRecord("UACE"))))).isEmpty();
    }

    @Test
    void requiresCandidateNumberForEachEducationRecord() {
        var invalidRecord = new AdmissionsDtos.EducationRecordRequest(
            "UCE", "Central College", "U1234", " ", 2024,
            List.of(new AdmissionsDtos.ResultRequest("Mathematics", "1", "UNEB")));

        assertThat(validator.validate(submissionWithEducationRecords(List.of(invalidRecord))))
            .anyMatch(violation -> violation.getPropertyPath().toString().contains("candidateNumber"));
    }

    private AdmissionsDtos.EducationRecordRequest educationRecord(String level) {
        return new AdmissionsDtos.EducationRecordRequest(level, "Central College", "U1234", "0123", 2024,
            List.of(new AdmissionsDtos.ResultRequest("Mathematics", "1", "UNEB")));
    }

    private AdmissionsDtos.ApplicationSubmissionRequest submissionWithEducationRecords(
            List<AdmissionsDtos.EducationRecordRequest> educationRecords) {
        return new AdmissionsDtos.ApplicationSubmissionRequest(
            "Amara", null, "Kato", "amara@example.org", "+256700000000",
            LocalDate.now().minusYears(20), "Female", "Ugandan", "Kampala", "Kampala",
            "Sam", null, "Kato", "Parent", "+256700000001", null,
            "Central College", "UCE and UACE", 2024, "August Intake", "Day",
            List.of(UUID.randomUUID()), List.of(), null, null, educationRecords);
    }

    private AdmissionsDtos.ApplicationSubmissionRequest submissionWithChoices(int count) {
        return new AdmissionsDtos.ApplicationSubmissionRequest(
            "Amara", null, "Kato", "amara@example.org", "+256700000000",
            LocalDate.now().minusYears(20), "Female", "Ugandan", "Kampala", "Kampala",
            "Sam", null, "Kato", "Parent", "+256700000001", null,
            "Central College", "UACE", 2024, "August Intake", "Day",
            IntStream.range(0, count).mapToObj(index -> UUID.randomUUID()).toList(),
            List.of(new AdmissionsDtos.ResultRequest("Mathematics", "A", "UNEB"))
        );
    }
}
