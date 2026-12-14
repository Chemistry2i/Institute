package com.server.TIMS.identity.api;

import com.server.TIMS.identity.domain.TrainingRequestStatus;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.UUID;

public final class StaffTrainingDtos {
    private StaffTrainingDtos() {}

    public record TrainingRequestCreate(@NotBlank @Size(max = 200) String trainingTitle,
                                        @Size(max = 200) String provider,
                                        @NotNull LocalDate startDate,
                                        @NotNull LocalDate endDate,
                                        @DecimalMin("0.00") BigDecimal cost,
                                        @Size(min = 3, max = 3) String currency) {}
    
    public record TrainingRequestDecision(@NotNull TrainingRequestStatus status) {}
    
    public record TrainingRequestResponse(UUID id, UUID accountId, String trainingTitle,
                                          String provider, LocalDate startDate, LocalDate endDate,
                                          BigDecimal cost, String currency, TrainingRequestStatus status,
                                          UUID approvedBy, Instant createdAt) {}
    
    public record TrainingRecordCreate(@NotNull LocalDateTime completedAt,
                                       @Size(max = 2000) String outcome,
                                       @Size(max = 100) String certificateReference) {}
    
    public record TrainingRecordResponse(UUID id, UUID accountId, UUID trainingRequestId,
                                         LocalDateTime completedAt, String outcome,
                                         String certificateReference, Instant createdAt) {}
}
