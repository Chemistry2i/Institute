package com.server.TIMS.student.api;

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

public final class StudentDigitalIdCardDtos {
    private StudentDigitalIdCardDtos() {}
    public record Response(UUID id, String cardNumber, String barcodeValue, String qrPayload, int versionNumber,
        String status, LocalDate validFrom, LocalDate validUntil, UUID studentId, String studentNumber,
        String firstName, String lastName, UUID programmeId, Instant issuedAt, UUID replacementOf) {}
    public record VerificationResponse(boolean valid, String status, LocalDate validUntil) {}
}
