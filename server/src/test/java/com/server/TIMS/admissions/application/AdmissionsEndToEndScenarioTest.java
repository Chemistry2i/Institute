package com.server.TIMS.admissions.application;

import com.server.TIMS.admissions.applicant.domain.ApplicantPortalSession;
import com.server.TIMS.admissions.domain.AdmissionFeeRefund;
import com.server.TIMS.security.PiiCryptoService;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class AdmissionsEndToEndScenarioTest {

    @Test
    void sessionIdleTimeoutExpiresInactiveSessions() {
        Instant issued = Instant.parse("2026-12-25T10:00:00Z");
        Instant expires = issued.plus(Duration.ofHours(8));
        ApplicantPortalSession session = new ApplicantPortalSession(
            UUID.randomUUID(), "hash-abc", issued, expires);

        assertThat(session.isActive(issued.plus(Duration.ofMinutes(20)), Duration.ofMinutes(30))).isTrue();
        assertThat(session.isActive(issued.plus(Duration.ofMinutes(31)), Duration.ofMinutes(30))).isFalse();

        session.touch(issued.plus(Duration.ofMinutes(25)));
        assertThat(session.isActive(issued.plus(Duration.ofMinutes(50)), Duration.ofMinutes(30))).isTrue();
        assertThat(session.isActive(issued.plus(Duration.ofMinutes(56)), Duration.ofMinutes(30))).isFalse();
    }

    @Test
    void refundEnforcesSeparationOfDutiesAndPayoutState() {
        UUID requester = UUID.randomUUID();
        UUID reviewer = UUID.randomUUID();
        AdmissionFeeRefund refund = new AdmissionFeeRefund(
            UUID.randomUUID(), "FW-REF-001", new BigDecimal("50000"), "UGX", "Duplicate payment", requester);

        assertThatThrownBy(() -> refund.decide(true, requester, "Self approve"))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessageContaining("requester");

        assertThatThrownBy(() -> refund.markPaidOut("PAYOUT-001"))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessageContaining("approved");

        refund.decide(true, reviewer, "Verified duplicate receipt");
        assertThat(refund.getStatus()).isEqualTo(AdmissionFeeRefund.STATUS_APPROVED);

        refund.markPaidOut("PAYOUT-001");
        assertThat(refund.getStatus()).isEqualTo(AdmissionFeeRefund.STATUS_PAID_OUT);
        assertThat(refund.getPayoutReference()).isEqualTo("PAYOUT-001");
    }

    @Test
    void piiCryptoRoundTripsAes256GcmCiphertext() {
        byte[] key = new byte[32];
        new SecureRandom().nextBytes(key);
        PiiCryptoService crypto = new PiiCryptoService(Base64.getEncoder().encodeToString(key));

        String original = "+256700123456";
        String encrypted = crypto.encrypt(original);
        assertThat(encrypted).startsWith("ENCv1:").isNotEqualTo(original);
        assertThat(crypto.decrypt(encrypted)).isEqualTo(original);
        assertThat(crypto.encrypt(encrypted)).isEqualTo(encrypted);
        assertThat(crypto.blindIndex("User@Example.COM")).isEqualTo(crypto.blindIndex("user@example.com"));
    }
}
