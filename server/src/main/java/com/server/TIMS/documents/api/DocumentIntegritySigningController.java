package com.server.TIMS.documents.api;

import com.server.TIMS.documents.repository.AcademicTranscriptRepository;
import com.server.TIMS.documents.repository.CertificateRepository;
import com.server.TIMS.documents.repository.IssuedDocumentRepository;
import com.server.TIMS.documents.application.DocumentIntegrityService;
import com.server.TIMS.documents.application.DocumentStorageService;
import com.server.TIMS.security.TenantContext;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/documents/integrity")
public class DocumentIntegritySigningController {
    private final CertificateRepository certificates;
    private final AcademicTranscriptRepository transcripts;
    private final IssuedDocumentRepository issuedDocuments;
    private final DocumentStorageService documentStorage;
    private final DocumentIntegrityService integrity;

    public DocumentIntegritySigningController(CertificateRepository certificates,
                                              AcademicTranscriptRepository transcripts,
                                              IssuedDocumentRepository issuedDocuments,
                                              DocumentStorageService documentStorage,
                                              DocumentIntegrityService integrity) {
        this.certificates = certificates;
        this.transcripts = transcripts;
        this.issuedDocuments = issuedDocuments;
        this.documentStorage = documentStorage;
        this.integrity = integrity;
    }

    @PostMapping("/certificates/{id}/sign")
    @PreAuthorize("hasAuthority('documents:write')")
    public Map<String,Object> signCertificate(@PathVariable UUID id) {
        UUID institutionId = TenantContext.requireInstitutionId();
        var certificate = certificates.findByIdAndInstitutionId(id, institutionId)
            .orElseThrow(() -> new IllegalArgumentException("Certificate not found"));
        String payload = "CERTIFICATE|" + certificate.getDocumentNumber() + "|"
            + certificate.getVerificationCode() + "|" + certificate.getAwardDate();
        String sha256 = integrity.sha256(payload);
        String qrPayload = integrity.sign(payload, "/verify/certificate/" + certificate.getVerificationCode(), sha256);
        certificate.attachIntegrity(sha256,
            "certificate/" + certificate.getDocumentNumber(),
            qrPayload);
        certificates.save(certificate);
        return Map.of("documentNumber", certificate.getDocumentNumber(),
            "sha256", sha256, "signedPayload", qrPayload);
    }

    @PostMapping("/transcripts/{id}/sign")
    @PreAuthorize("hasAuthority('documents:write')")
    public Map<String,Object> signTranscript(@PathVariable UUID id) {
        UUID institutionId = TenantContext.requireInstitutionId();
        var transcript = transcripts.findByIdAndInstitutionId(id, institutionId)
            .orElseThrow(() -> new IllegalArgumentException("Transcript not found"));
        String payload = "TRANSCRIPT|" + transcript.getDocumentNumber() + "|"
            + transcript.getVerificationCode() + "|" + transcript.getIssuedAt();
        String sha256 = integrity.sha256(payload);
        String qrPayload = integrity.sign(payload, "/verify/transcript/" + transcript.getVerificationCode(), sha256);
        transcript.attachIntegrity(sha256,
            "transcript/" + transcript.getDocumentNumber(),
            qrPayload);
        transcripts.save(transcript);
        return Map.of("documentNumber", transcript.getDocumentNumber(),
            "sha256", sha256, "signedPayload", qrPayload);
    }

    @PostMapping("/official/{id}/sign")
    @PreAuthorize("hasAuthority('documents:write')")
    public Map<String,Object> signOfficial(@PathVariable UUID id) {
        UUID institutionId = TenantContext.requireInstitutionId();
        var issued = issuedDocuments.findByIdAndInstitutionId(id, institutionId)
            .orElseThrow(() -> new IllegalArgumentException("Issued document not found"));
        if (issued.getSha256Hash() == null || issued.getStorageKey() == null) {
            throw new IllegalStateException("The issued document has no stored file integrity data");
        }
        byte[] file = documentStorage.retrieve(issued.getStorageKey(), issued.getCloudinaryPublicId(),
            issued.getCloudinaryResourceType(), issued.getCloudinaryFormat(), issued.getCloudinaryVersion());
        if (!issued.getSha256Hash().equals(integrity.sha256(file))) {
            throw new IllegalStateException("The issued document failed its integrity check");
        }
        String payload = "OFFICIAL|" + issued.getReference() + "|" + issued.getIssuedAt()
            + "|" + issued.getSha256Hash();
        String signedPayload = integrity.sign(payload, "/verify/official/" + issued.getReference(),
            issued.getSha256Hash());
        issued.attachSignedPayload(signedPayload);
        issuedDocuments.save(issued);
        return Map.of("documentNumber", issued.getReference(),
            "sha256", issued.getSha256Hash(), "signedPayload", signedPayload);
    }
}
