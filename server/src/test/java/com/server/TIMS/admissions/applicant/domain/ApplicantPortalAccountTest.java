package com.server.TIMS.admissions.applicant.domain;

import org.junit.jupiter.api.Test;

import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;

class ApplicantPortalAccountTest {
    @Test
    void accountIsVerifiedWhenEitherContactIsVerified() {
        ApplicantPortalAccount emailVerified = new ApplicantPortalAccount(
            "applicant@example.test", "+256700123456", "hash", "Test", "Applicant");
        emailVerified.verifyEmail(Instant.now());

        ApplicantPortalAccount phoneVerified = new ApplicantPortalAccount(
            "applicant@example.test", "+256700123456", "hash", "Test", "Applicant");
        phoneVerified.verifyPhone(Instant.now());

        assertThat(emailVerified.isVerified()).isTrue();
        assertThat(phoneVerified.isVerified()).isTrue();
    }

    @Test
    void accountIsNotVerifiedUntilAtLeastOneContactIsVerified() {
        ApplicantPortalAccount account = new ApplicantPortalAccount(
            "applicant@example.test", "+256700123456", "hash", "Test", "Applicant");

        assertThat(account.isVerified()).isFalse();
    }
}
