package com.server.TIMS.library.api;

import com.server.TIMS.library.domain.LibraryCopyStatus;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;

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
                                   @Size(max = 120) String subject,
                                   @Min(1000) @Max(9999)
                                   Integer publicationYear) {}
    public record CopyRequest(@NotBlank @Size(max = 50) String barcode,
                              @NotBlank @Size(max = 100) String location) {}
    public record CatalogueResponse(UUID id, String title, String author, String isbn, String publisher,
                                    String subject, Integer publicationYear, long availableCopies) {}
    public record CopyResponse(UUID id, UUID catalogueItemId, String barcode, String location,
                               LibraryCopyStatus status) {}
    public record CheckoutRequest(@NotBlank @Size(max = 50) String barcode,
                                  @NotBlank @Size(max = 30) String studentNumber) {}
    public record LoanResponse(UUID id, String barcode, String title, String studentNumber,
                               String studentName, Instant issuedAt, LocalDate dueOn,
                               int renewalCount, long overdueDays) {}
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
}
