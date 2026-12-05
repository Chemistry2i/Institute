package com.server.TIMS.documents.api;

import com.server.TIMS.documents.application.DocumentIntegrityService;
import com.server.TIMS.documents.application.DocumentStorageService;
import com.server.TIMS.documents.domain.AcademicTranscript;
import com.server.TIMS.documents.domain.Certificate;
import com.server.TIMS.documents.domain.DocumentTemplate;
import com.server.TIMS.documents.domain.IssuedDocument;
import com.server.TIMS.documents.repository.AcademicTranscriptRepository;
import com.server.TIMS.documents.repository.CertificateRepository;
import com.server.TIMS.documents.repository.IssuedDocumentRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.LocalDate;
import java.math.BigDecimal;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class DocumentIntegrityVerificationTest {
    private static final String SECRET = "a-production-grade-document-integrity-secret";

    private CertificateRepository certificates;
    private AcademicTranscriptRepository transcripts;
    private IssuedDocumentRepository issuedDocuments;
    private DocumentStorageService storage;
    private DocumentIntegrityService integrity;
    private CertificateVerificationController controller;

    @BeforeEach
    void setUp() {
        certificates = mock(CertificateRepository.class);
        transcripts = mock(AcademicTranscriptRepository.class);
        issuedDocuments = mock(IssuedDocumentRepository.class);
        storage = mock(DocumentStorageService.class);
        integrity = new DocumentIntegrityService(SECRET);
        controller = new CertificateVerificationController(
            certificates, transcripts, issuedDocuments, integrity, storage);
    }

    @Test
    void verifiesValidCertificateAndRejectsTamperedFields() {
        Certificate certificate = new Certificate(UUID.randomUUID(), null, "CERT-17", "verify-17",
            UUID.randomUUID(), "DEGREE", "FIRST", LocalDate.of(2025, 6, 1), UUID.randomUUID());
        String payload = "CERTIFICATE|CERT-17|verify-17|2025-06-01";
        String sha256 = integrity.sha256(payload);
        certificate.attachIntegrity(sha256, "certificate/CERT-17",
            integrity.sign(payload, "/verify/certificate/verify-17", sha256));
        when(certificates.findByVerificationCode("verify-17")).thenReturn(Optional.of(certificate));

        assertEquals("VALID", controller.verifyCertificate("verify-17").get("integrityStatus"));

        ReflectionTestUtils.setField(certificate, "documentNumber", "CERT-18");
        assertEquals("INVALID", controller.verifyCertificate("verify-17").get("integrityStatus"));
    }

    @Test
    void reportsUnsignedDocumentsAsPending() {
        Certificate certificate = new Certificate(UUID.randomUUID(), null, "CERT-19", "verify-19",
            UUID.randomUUID(), "DEGREE", null, LocalDate.of(2025, 6, 1), UUID.randomUUID());
        when(certificates.findByVerificationCode("verify-19")).thenReturn(Optional.of(certificate));

        assertEquals("PENDING", controller.verifyCertificate("verify-19").get("integrityStatus"));
    }

    @Test
    void verifiesTranscriptAndRejectsTamperedFields() {
        AcademicTranscript transcript = new AcademicTranscript(UUID.randomUUID(), "TR-17", "verify-tr-17",
            UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID(), new BigDecimal("3.50"), 120,
            "OFFICIAL", UUID.randomUUID());
        String payload = "TRANSCRIPT|TR-17|verify-tr-17|" + transcript.getIssuedAt();
        String sha256 = integrity.sha256(payload);
        transcript.attachIntegrity(sha256, "transcript/TR-17",
            integrity.sign(payload, "/verify/transcript/verify-tr-17", sha256));
        when(transcripts.findByVerificationCode("verify-tr-17")).thenReturn(Optional.of(transcript));

        assertEquals("VALID", controller.verifyTranscript("verify-tr-17").get("integrityStatus"));

        ReflectionTestUtils.setField(transcript, "documentNumber", "TR-18");
        assertEquals("INVALID", controller.verifyTranscript("verify-tr-17").get("integrityStatus"));
    }

    @Test
    void verifiesOfficialFileHashAndSignature() {
        byte[] file = "%PDF-integrity-test".getBytes(java.nio.charset.StandardCharsets.UTF_8);
        DocumentTemplate template = mock(DocumentTemplate.class);
        when(template.getName()).thenReturn("Template");
        when(template.getDocumentTitle()).thenReturn("Official Document");
        when(template.getInstitutionName()).thenReturn("Institute");
        when(template.getVersion()).thenReturn(1);
        IssuedDocument issued = new IssuedDocument("OFF-17", UUID.randomUUID(), "STU-17",
            "Student", "Student Name", UUID.randomUUID(), template, null);
        issued.attachFile("file.pdf", null, null, null, null, 0,
            integrity.sha256(file), file.length);
        String payload = "OFFICIAL|OFF-17|" + issued.getIssuedAt() + "|" + issued.getSha256Hash();
        issued.attachSignedPayload(integrity.sign(payload, "/verify/official/OFF-17", issued.getSha256Hash()));
        when(issuedDocuments.findByReference("OFF-17")).thenReturn(Optional.of(issued));
        when(storage.retrieve("file.pdf", null, null, null, 0L)).thenReturn(file);

        assertEquals("VALID", controller.verifyOfficial("OFF-17").get("integrityStatus"));

        when(storage.retrieve("file.pdf", null, null, null, 0L)).thenReturn("tampered".getBytes());
        assertEquals("INVALID", controller.verifyOfficial("OFF-17").get("integrityStatus"));
    }

    @Test
    void rejectsSigningWhenSecretIsMissingOrWeak() {
        DocumentIntegrityService missingSecret = new DocumentIntegrityService("");
        DocumentIntegrityService weakSecret = new DocumentIntegrityService("too-short");

        assertThrows(IllegalStateException.class, () -> missingSecret.sign("payload", "/verify", "hash"));
        assertThrows(IllegalStateException.class, () -> weakSecret.sign("payload", "/verify", "hash"));
    }
}
