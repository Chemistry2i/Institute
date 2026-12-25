package com.server.TIMS.security;

import jakarta.annotation.PostConstruct;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.Cipher;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.HexFormat;

/**
 * Provides AES-256-GCM authenticated encryption at rest for sensitive PII fields
 * and deterministic SHA-256 blind indexing for lookup columns.
 */
@Component
public class PiiCryptoService {
    private static final Logger LOGGER = LoggerFactory.getLogger(PiiCryptoService.class);
    private static final String PREFIX = "ENCv1:";
    private static final String TRANSFORMATION = "AES/GCM/NoPadding";
    private static final int IV_BYTES = 12;
    private static final int TAG_BITS = 128;
    private static final SecureRandom RANDOM = new SecureRandom();

    private static volatile PiiCryptoService activeInstance;

    private final SecretKeySpec keySpec;

    public PiiCryptoService(
        @Value("${app.security.pii-encryption-key:}") String base64Key
    ) {
        if (base64Key == null || base64Key.isBlank()) {
            LOGGER.warn("app.security.pii-encryption-key is not set; PII encryption at rest is running in passthrough mode.");
            this.keySpec = null;
        } else {
            byte[] decoded = Base64.getDecoder().decode(base64Key.trim());
            if (decoded.length != 32) {
                throw new IllegalArgumentException("app.security.pii-encryption-key must decode to exactly 32 bytes (AES-256)");
            }
            this.keySpec = new SecretKeySpec(decoded, "AES");
        }
    }

    @PostConstruct
    void register() {
        activeInstance = this;
    }

    public static PiiCryptoService active() {
        return activeInstance;
    }

    public boolean isEnabled() {
        return keySpec != null;
    }

    public String encrypt(String plaintext) {
        if (plaintext == null || plaintext.isEmpty() || keySpec == null) {
            return plaintext;
        }
        if (plaintext.startsWith(PREFIX)) {
            return plaintext;
        }
        try {
            byte[] iv = new byte[IV_BYTES];
            RANDOM.nextBytes(iv);
            Cipher cipher = Cipher.getInstance(TRANSFORMATION);
            cipher.init(Cipher.ENCRYPT_MODE, keySpec, new GCMParameterSpec(TAG_BITS, iv));
            byte[] cipherBytes = cipher.doFinal(plaintext.getBytes(StandardCharsets.UTF_8));
            ByteBuffer combined = ByteBuffer.allocate(iv.length + cipherBytes.length);
            combined.put(iv);
            combined.put(cipherBytes);
            return PREFIX + Base64.getEncoder().encodeToString(combined.array());
        } catch (Exception ex) {
            throw new IllegalStateException("Failed to encrypt PII value", ex);
        }
    }

    public String decrypt(String stored) {
        if (stored == null || stored.isEmpty() || !stored.startsWith(PREFIX) || keySpec == null) {
            return stored;
        }
        try {
            byte[] combined = Base64.getDecoder().decode(stored.substring(PREFIX.length()));
            ByteBuffer buffer = ByteBuffer.wrap(combined);
            byte[] iv = new byte[IV_BYTES];
            buffer.get(iv);
            byte[] cipherBytes = new byte[buffer.remaining()];
            buffer.get(cipherBytes);
            Cipher cipher = Cipher.getInstance(TRANSFORMATION);
            cipher.init(Cipher.DECRYPT_MODE, keySpec, new GCMParameterSpec(TAG_BITS, iv));
            return new String(cipher.doFinal(cipherBytes), StandardCharsets.UTF_8);
        } catch (Exception ex) {
            throw new IllegalStateException("Failed to decrypt PII value", ex);
        }
    }

    public String blindIndex(String value) {
        if (value == null || value.isBlank()) return null;
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] digest = md.digest(value.trim().toLowerCase().getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (Exception ex) {
            throw new IllegalStateException("SHA-256 is unavailable", ex);
        }
    }
}
