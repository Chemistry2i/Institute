package com.server.TIMS.documents.api;

import com.server.TIMS.documents.repository.AcademicTranscriptRepository;
import com.server.TIMS.documents.repository.CertificateRepository;
import com.server.TIMS.documents.repository.IssuedDocumentRepository;
import com.server.TIMS.documents.application.DocumentIntegrityService;
import com.server.TIMS.documents.application.DocumentStorageService;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.util.Map;

@RestController
@RequestMapping("/documents/verify")
public class CertificateVerificationController {
    private final CertificateRepository certificates;
    private final AcademicTranscriptRepository transcripts;
    private final IssuedDocumentRepository issuedDocuments;
    private final DocumentIntegrityService integrity;
    private final DocumentStorageService documentStorage;

    public CertificateVerificationController(CertificateRepository certificates,
                                             AcademicTranscriptRepository transcripts,
                                             IssuedDocumentRepository issuedDocuments,
                                             DocumentIntegrityService integrity,
                                             DocumentStorageService documentStorage) {
        this.certificates = certificates;
        this.transcripts = transcripts;
        this.issuedDocuments = issuedDocuments;
        this.integrity = integrity;
        this.documentStorage = documentStorage;
    }

    @GetMapping("/certificate/{verificationCode}")
    public Map<String, Object> verifyCertificate(@PathVariable String verificationCode) {
        var certificate = certificates.findByVerificationCode(verificationCode)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Certificate not found"));
        String payload = "CERTIFICATE|" + certificate.getDocumentNumber() + "|"
            + certificate.getVerificationCode() + "|" + certificate.getAwardDate();
        return Map.of(
            "documentNumber", certificate.getDocumentNumber(),
            "documentStatus", certificate.getStatus(),
            "integrityStatus", certificateIntegrityStatus(certificate, payload),
            "sha256", certificate.getSha256Hash() == null ? "" : certificate.getSha256Hash(),
            "issuedAt", certificate.getIssuedAt().toString()
        );
    }

    @GetMapping("/transcript/{verificationCode}")
    public Map<String, Object> verifyTranscript(@PathVariable String verificationCode) {
        var transcript = transcripts.findByVerificationCode(verificationCode)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Transcript not found"));
        String payload = "TRANSCRIPT|" + transcript.getDocumentNumber() + "|"
            + transcript.getVerificationCode() + "|" + transcript.getIssuedAt();
        return Map.of(
            "documentNumber", transcript.getDocumentNumber(),
            "documentStatus", transcript.getStatus(),
            "integrityStatus", transcriptIntegrityStatus(transcript, payload),
            "sha256", transcript.getSha256Hash() == null ? "" : transcript.getSha256Hash(),
            "issuedAt", transcript.getIssuedAt().toString()
        );
    }

    @GetMapping("/official/{reference}")
    public Map<String, Object> verifyOfficial(@PathVariable String reference) {
        var issued = issuedDocuments.findByReference(reference)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Issued document not found"));
        String status = "PENDING";
        if (issued.getSha256Hash() != null && issued.getSignedPayload() != null) {
            status = "INVALID";
            try {
                byte[] file = documentStorage.retrieve(issued.getStorageKey(), issued.getCloudinaryPublicId(),
                    issued.getCloudinaryResourceType(), issued.getCloudinaryFormat(), issued.getCloudinaryVersion());
                String actualHash = integrity.sha256(file);
                String payload = "OFFICIAL|" + issued.getReference() + "|" + issued.getIssuedAt()
                    + "|" + issued.getSha256Hash();
                if (issued.getSha256Hash().equals(actualHash)
                    && integrity.verifySignature(payload, "/verify/official/" + issued.getReference(),
                        issued.getSha256Hash(), issued.getSignedPayload())) {
                    status = "VALID";
                }
            } catch (RuntimeException ignored) {
                status = "INVALID";
            }
        } else if (issued.getSha256Hash() != null || issued.getSignedPayload() != null) {
            status = "INVALID";
        }
        return Map.of(
            "documentNumber", issued.getReference(),
            "documentStatus", issued.getStatus(),
            "integrityStatus", status,
            "sha256", issued.getSha256Hash() == null ? "" : issued.getSha256Hash(),
            "issuedAt", issued.getIssuedAt().toString()
        );
    }

    private String certificateIntegrityStatus(com.server.TIMS.documents.domain.Certificate certificate,
                                              String payload) {
        return verifyStructuredDocument(certificate.getSha256Hash(), certificate.getSignedPayload(),
            "/verify/certificate/" + certificate.getVerificationCode(), payload);
    }

    private String transcriptIntegrityStatus(com.server.TIMS.documents.domain.AcademicTranscript transcript,
                                             String payload) {
        return verifyStructuredDocument(transcript.getSha256Hash(), transcript.getSignedPayload(),
            "/verify/transcript/" + transcript.getVerificationCode(), payload);
    }

    private String verifyStructuredDocument(String sha256, String signedPayload, String path, String payload) {
        if (sha256 == null && signedPayload == null) return "PENDING";
        if (sha256 == null || signedPayload == null) return "INVALID";
        return integrity.verify(payload, path, sha256, signedPayload) ? "VALID" : "INVALID";
    }
}
