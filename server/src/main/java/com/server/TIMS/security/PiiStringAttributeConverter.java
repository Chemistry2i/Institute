package com.server.TIMS.security;

import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;

/**
 * Transparent JPA AttributeConverter for AES-256-GCM encrypted PII columns.
 * Falls back cleanly to plaintext when no encryption key is configured (local dev)
 * and remains readable for legacy unencrypted rows during zero-downtime rollouts.
 */
@Converter
public class PiiStringAttributeConverter implements AttributeConverter<String, String> {
    @Override
    public String convertToDatabaseColumn(String attribute) {
        PiiCryptoService crypto = PiiCryptoService.active();
        return crypto == null ? attribute : crypto.encrypt(attribute);
    }

    @Override
    public String convertToEntityAttribute(String dbData) {
        PiiCryptoService crypto = PiiCryptoService.active();
        return crypto == null ? dbData : crypto.decrypt(dbData);
    }
}
