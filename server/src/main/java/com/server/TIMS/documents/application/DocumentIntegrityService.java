package com.server.TIMS.documents.application;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.HexFormat;

@Service
public class DocumentIntegrityService {
    private final String integritySecret;

    public DocumentIntegrityService(
        @Value("${app.documents.integrity-secret:}") String integritySecret
    ) {
        this.integritySecret = integritySecret == null ? "" : integritySecret;
    }

    public String sha256(String value) {
        return sha256(value.getBytes(StandardCharsets.UTF_8));
    }

    public String sha256(byte[] value) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(value));
        } catch (Exception exception) {
            throw new IllegalStateException("SHA-256 unavailable", exception);
        }
    }

    public String sign(String canonicalPayload, String verificationPath, String sha256) {
        return verificationPath + "|SHA256:" + sha256 + "|HMAC:" + hmac(canonicalPayload);
    }

    public boolean verify(String canonicalPayload, String verificationPath,
                          String storedSha256, String signedPayload) {
        if (storedSha256 == null || !constantTimeEquals(sha256(canonicalPayload), storedSha256)) {
            return false;
        }
        return verifySignature(canonicalPayload, verificationPath, storedSha256, signedPayload);
    }

    public boolean verifySignature(String canonicalPayload, String verificationPath,
                                   String storedSha256, String signedPayload) {
        if (storedSha256 == null || signedPayload == null) return false;
        try {
            return constantTimeEquals(sign(canonicalPayload, verificationPath, storedSha256), signedPayload);
        } catch (IllegalStateException exception) {
            return false;
        }
    }

    private String hmac(String value) {
        if (integritySecret.getBytes(StandardCharsets.UTF_8).length < 32
            || integritySecret.isBlank()
            || "change-this-document-integrity-secret".equals(integritySecret)) {
            throw new IllegalStateException("A strong app.documents.integrity-secret must be configured");
        }
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(integritySecret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
            return HexFormat.of().formatHex(mac.doFinal(value.getBytes(StandardCharsets.UTF_8)));
        } catch (Exception exception) {
            throw new IllegalStateException("Document HMAC unavailable", exception);
        }
    }

    private boolean constantTimeEquals(String left, String right) {
        return MessageDigest.isEqual(left.getBytes(StandardCharsets.UTF_8), right.getBytes(StandardCharsets.UTF_8));
    }
}
