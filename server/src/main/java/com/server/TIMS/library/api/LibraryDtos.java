package com.server.TIMS.library.api;

import com.server.TIMS.library.domain.LibraryCopyStatus;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotEmpty;

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;
import com.server.TIMS.library.domain.LibraryReservationStatus;

public final class LibraryDtos {
    private LibraryDtos() {}

    public record CatalogueRequest(@NotBlank @Size(max = 240) String title,
                                   @NotBlank @Size(max = 160) String author,
                                   @Size(max = 20) String isbn,
                                   @Size(max = 160) String publisher,
                                   @Size(max = 100) String edition,
                                   @Size(max = 120) String subject,
                                   @Min(1000) @Max(9999)
                                   Integer publicationYear) {
        public CatalogueRequest(String title, String author, String isbn, String publisher,
                                String subject, Integer publicationYear) {
            this(title, author, isbn, publisher, null, subject, publicationYear);
        }
    }
    public record CopyRequest(@NotBlank @Size(max = 50) String barcode,
                              @NotBlank @Size(max = 100) String location) {}
    public record BarcodeDuplicateCheckRequest(
        @NotEmpty @Size(max = 500) java.util.List<@NotBlank @Size(max = 50) String> barcodes) {}
    public record BarcodeDuplicateCheckResponse(java.util.List<String> existingBarcodes) {}
    public record CatalogueResponse(UUID id, String title, String author, String isbn, String publisher,
                                    String edition, String subject, Integer publicationYear, long availableCopies) {
        public CatalogueResponse(UUID id, String title, String author, String isbn, String publisher,
                                 String subject, Integer publicationYear, long availableCopies) {
            this(id, title, author, isbn, publisher, null, subject, publicationYear, availableCopies);
        }
    }
    public record CopyResponse(UUID id, UUID catalogueItemId, String barcode, String location,
                               LibraryCopyStatus status) {}
    public record CheckoutRequest(@NotBlank @Size(max = 50) String barcode,
                                  @NotBlank @Size(max = 30) String studentNumber) {}
    public record LoanResponse(UUID id, String barcode, String title, String studentNumber,
                               String studentName, Instant issuedAt, LocalDate dueOn,
                               int renewalCount, long overdueDays, java.util.List<FineTotal> fines,
                               String currency) {}
    public record FineTotal(String currency, java.math.BigDecimal amount) {}
    public record ClearanceRequest(@NotBlank @Size(max = 30) String studentNumber) {}
    public record ClearanceResponse(UUID id, String studentNumber, String studentName, String status,
                                    String reason, Instant checkedAt) {}
    public record Summary(long catalogueTitles, long availableCopies, long activeLoans, long overdueLoans) {}
    public record CopyStatusRequest(@NotNull LibraryCopyStatus status) {}
    public record BulkImportResult(int createdTitles, int createdCopies) {}
    public record ReservationRequest(@NotBlank @Size(max = 30) String studentNumber,
                                      @NotNull UUID catalogueItemId) {}
    public record ReservationResponse(UUID id, UUID catalogueItemId, String title,
                                      UUID studentId, String studentNumber, String studentName,
                                      UUID copyId, String copyBarcode, LibraryReservationStatus status,
                                      java.time.Instant requestedAt, java.time.Instant expiresAt,
                                      java.time.Instant readyAt) {}
    public record LibraryPolicyResponse(int loanDays, int maxRenewals, int holdPickupHours,
                                        int reservationExpiryDays, int dueReminderDays,
                                        int firstOverdueNoticeDays, int secondOverdueNoticeDays,
                                        int finalOverdueNoticeDays, int fineGraceDays,
                                        java.math.BigDecimal finePerDay, java.math.BigDecimal fineCap,
                                        String currency, Instant updatedAt) {}
    public record LibraryPolicyRequest(@Min(1) @Max(365) int loanDays,
                                       @Min(0) @Max(10) int maxRenewals,
                                       @Min(1) @Max(720) int holdPickupHours,
                                       @Min(1) @Max(365) int reservationExpiryDays,
                                       @Min(0) @Max(30) int dueReminderDays,
                                       @Min(1) @Max(365) int firstOverdueNoticeDays,
                                       @Min(1) @Max(365) int secondOverdueNoticeDays,
                                       @Min(1) @Max(365) int finalOverdueNoticeDays,
                                       @Min(0) @Max(365) int fineGraceDays,
                                       @NotNull @DecimalMin("0.0000") @Digits(integer = 15, fraction = 4)
                                       java.math.BigDecimal finePerDay,
                                       @DecimalMin("0.0000") @Digits(integer = 15, fraction = 4)
                                       java.math.BigDecimal fineCap) {}
}
