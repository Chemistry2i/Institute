package com.server.TIMS.accommodation.api;

import com.server.TIMS.accommodation.domain.AccommodationApplicationStatus;
import com.server.TIMS.accommodation.domain.MaintenancePriority;
import com.server.TIMS.accommodation.domain.MaintenanceStatus;
import com.server.TIMS.accommodation.domain.RoomAllocationStatus;
import com.server.TIMS.finance.api.FinanceDtos;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

public final class AccommodationDtos {
    private AccommodationDtos() {}

    public record ResidenceRequest(@NotBlank @Size(max = 30) String code,
                                  @NotBlank @Size(max = 150) String name,
                                  @NotBlank @Size(max = 250) String location,
                                  boolean active) {}
    public record RoomRequest(@NotNull UUID residenceId, @NotBlank @Size(max = 30) String roomNumber,
                              @NotBlank @Size(max = 40) String roomType, @Min(1) int capacity,
                              @NotNull @DecimalMin(value = "0.00") @Digits(integer = 17, fraction = 2)
                              BigDecimal feePerPeriod,
                              @NotBlank @Pattern(regexp = "[A-Za-z]{3}") String currency,
                              boolean active) {}
    public record BulkRoomRequest(@NotNull UUID residenceId,
                                  @Size(max = 20) String wingPrefix,
                                  @Size(max = 4) String separator,
                                  @Min(0) @Max(100000) int startNumber,
                                  @Min(0) @Max(100000) int endNumber,
                                  @Min(0) @Max(6) int zeroPad,
                                  @NotBlank @Size(max = 40) String roomType,
                                  @Min(1) int capacity,
                                  @NotNull @DecimalMin(value = "0.00") @Digits(integer = 17, fraction = 2)
                                  BigDecimal feePerPeriod,
                                  @NotBlank @Pattern(regexp = "[A-Za-z]{3}") String currency,
                                  boolean active) {}
    public record BulkRoomResponse(int requestedCount, int createdCount, int skippedCount,
                                   java.util.List<String> sampleNumbers) {}
    public record ApplicationRequest(@NotNull UUID studentId, @NotNull UUID academicPeriodId,
                                    UUID preferredResidenceId,
                                    @NotBlank @Size(max = 2000) String requestNote) {}
    public record StudentApplicationRequest(@NotNull UUID academicPeriodId, UUID preferredResidenceId,
                                           @NotBlank @Size(max = 2000) String requestNote) {}
    public record DecisionRequest(@NotNull AccommodationApplicationStatus status,
                                  @NotBlank @Size(max = 1000) String decisionNote) {}
    public record AllocationRequest(@NotNull UUID roomId, @NotNull LocalDate checkInDate,
                                    @NotNull LocalDate checkOutDate) {}
    public record MaintenanceRequest(@NotNull UUID roomId, @NotBlank @Size(max = 180) String title,
                                     @NotBlank @Size(max = 2000) String description,
                                     @NotNull MaintenancePriority priority) {}
    public record MaintenanceStatusRequest(@NotNull MaintenanceStatus status,
                                           @Size(max = 1000) String resolutionNote) {}

    public record ResidenceResponse(UUID id, String code, String name, String location, boolean active,
                                    long totalBeds, long occupiedBeds, long availableBeds, long roomCount) {}
    public record RoomResponse(UUID id, UUID residenceId, String residenceName, String roomNumber,
                              String roomType, int capacity, long occupiedBeds, long availableBeds,
                              BigDecimal feePerPeriod, String currency, boolean active) {}
    public record ApplicationResponse(UUID id, String reference, UUID studentId, String studentNumber,
                                      String studentName, UUID academicPeriodId, String academicYear,
                                      String semester, UUID preferredResidenceId, String preferredResidenceName,
                                      String requestNote, AccommodationApplicationStatus status,
                                      String decisionNote, Instant createdAt, Instant reviewedAt,
                                      UUID allocationId, UUID roomId, String roomNumber) {}
    public record AllocationResponse(UUID id, UUID applicationId, UUID studentId, String studentNumber,
                                     String studentName, UUID academicPeriodId, String academicYear,
                                     UUID residenceId, String residenceName, UUID roomId, String roomNumber,
                                     LocalDate checkInDate, LocalDate checkOutDate,
                                     RoomAllocationStatus status, Instant createdAt) {}
    public record AllocationHistoryResponse(UUID id, String actorName, String action,
                                            String details, Instant occurredAt) {}
    public record LinkInvoiceRequest(@NotNull UUID invoiceId) {}
    public record AllocationInvoiceResponse(FinanceDtos.InvoiceResponse invoice) {}
    public record MaintenanceResponse(UUID id, UUID roomId, String residenceName, String roomNumber,
                                     String title, String description, MaintenancePriority priority,
                                     MaintenanceStatus status, Instant createdAt,
                                     String resolutionNote, Instant resolvedAt) {}
    public record OverviewResponse(long residenceCount, long totalBeds, long occupiedBeds,
                                   long availableBeds, long pendingApplications, long checkedInResidents,
                                   long openMaintenanceRequests) {}
    public record AcademicPeriodOption(UUID id, String academicYear, String semester,
                                       LocalDate startsOn, LocalDate endsOn) {}
}
