package com.server.TIMS.documents.api;

import com.server.TIMS.documents.repository.AcademicTranscriptRepository;
import com.server.TIMS.documents.repository.CertificateRepository;
import com.server.TIMS.documents.repository.IssuedDocumentRepository;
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

    public CertificateVerificationController(CertificateRepository certificates,
                                             AcademicTranscriptRepository transcripts,
                                             IssuedDocumentRepository issuedDocuments) {
        this.certificates = certificates;
        this.transcripts = transcripts;
        this.issuedDocuments = issuedDocuments;
    }

    @GetMapping("/certificate/{verificationCode}")
    public Map<String, Object> verifyCertificate(@PathVariable String verificationCode) {
        var certificate = certificates.findByVerificationCode(verificationCode)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Certificate not found"));
        return Map.of(
            "documentNumber", certificate.getDocumentNumber(),
            "documentStatus", certificate.getStatus(),
            "integrityStatus", certificate.getSha256Hash() == null ? "PENDING" : "HASH_RECORDED",
            "sha256", certificate.getSha256Hash() == null ? "" : certificate.getSha256Hash(),
            "issuedAt", certificate.getIssuedAt().toString()
        );
    }

    @GetMapping("/transcript/{verificationCode}")
    public Map<String, Object> verifyTranscript(@PathVariable String verificationCode) {
        var transcript = transcripts.findByVerificationCode(verificationCode)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Transcript not found"));
        return Map.of(
            "documentNumber", transcript.getDocumentNumber(),
            "documentStatus", transcript.getStatus(),
            "integrityStatus", transcript.getSha256Hash() == null ? "PENDING" : "HASH_RECORDED",
            "sha256", transcript.getSha256Hash() == null ? "" : transcript.getSha256Hash(),
            "issuedAt", transcript.getIssuedAt().toString()
        );
    }

    @GetMapping("/official/{reference}")
    public Map<String, Object> verifyOfficial(@PathVariable String reference) {
        var issued = issuedDocuments.findByReference(reference)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Issued document not found"));
        return Map.of(
            "documentNumber", issued.getReference(),
            "documentStatus", issued.getStatus(),
            "integrityStatus", issued.getSha256Hash() == null ? "PENDING" : "HASH_RECORDED",
            "sha256", issued.getSha256Hash() == null ? "" : issued.getSha256Hash(),
            "issuedAt", issued.getIssuedAt().toString()
        );
    }
}
