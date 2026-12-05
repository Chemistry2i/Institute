package com.server.TIMS.documents.api;

import com.server.TIMS.documents.repository.AcademicTranscriptRepository;
import com.server.TIMS.documents.repository.CertificateRepository;
import com.server.TIMS.security.TenantContext;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.HexFormat;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/documents/integrity")
public class DocumentIntegritySigningController {
    private final CertificateRepository certificates;
    private final AcademicTranscriptRepository transcripts;

    @Value("${app.documents.integrity-secret:change-this-document-integrity-secret}")
    private String integritySecret;

    public DocumentIntegritySigningController(CertificateRepository certificates,
                                              AcademicTranscriptRepository transcripts) {
        this.certificates = certificates;
        this.transcripts = transcripts;
    }

    @PostMapping("/certificates/{id}/sign")
    @PreAuthorize("hasAuthority('documents:write')")
    public Map<String,Object> signCertificate(@PathVariable UUID id) {
        UUID institutionId = TenantContext.requireInstitutionId();
        var certificate = certificates.findByIdAndInstitutionId(id, institutionId)
            .orElseThrow(() -> new IllegalArgumentException("Certificate not found"));
        String payload = "CERTIFICATE|" + certificate.getDocumentNumber() + "|"
            + certificate.getVerificationCode() + "|" + certificate.getAwardDate();
        String signature = hmac(payload);
        String sha256 = sha256(payload);
        String qrPayload = "/verify/certificate/" + certificate.getVerificationCode()
            + "|SHA256:" + sha256 + "|HMAC:" + signature;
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
        String signature = hmac(payload);
        String sha256 = sha256(payload);
        String qrPayload = "/verify/transcript/" + transcript.getVerificationCode()
            + "|SHA256:" + sha256 + "|HMAC:" + signature;
        transcript.attachIntegrity(sha256,
            "transcript/" + transcript.getDocumentNumber(),
            qrPayload);
        transcripts.save(transcript);
        return Map.of("documentNumber", transcript.getDocumentNumber(),
            "sha256", sha256, "signedPayload", qrPayload);
    }

    private String sha256(String value) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256")
                .digest(value.getBytes(StandardCharsets.UTF_8)));
        } catch (Exception exception) {
            throw new IllegalStateException("SHA-256 unavailable", exception);
        }
    }

    private String hmac(String value) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(integritySecret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
            return HexFormat.of().formatHex(mac.doFinal(value.getBytes(StandardCharsets.UTF_8)));
        } catch (Exception exception) {
            throw new IllegalStateException("Document HMAC unavailable", exception);
        }
    }
}
