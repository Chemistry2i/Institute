package com.server.TIMS.identity.api;

import com.server.TIMS.identity.domain.StaffEmploymentStatus;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.Size;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public final class StaffDtos {
    private StaffDtos() {}

    public record CreateRequest(@NotBlank @Size(max = 30) String employeeNumber,
                                @NotBlank @Size(max = 80) String firstName,
                                @NotBlank @Size(max = 80) String lastName,
                                @NotBlank @Size(max = 180) String email,
                                @NotBlank @Size(max = 100) String jobTitle,
                                @Size(max = 100) String department,
                                @NotBlank @Size(max = 30) String employmentType,
                                @NotNull @PastOrPresent LocalDate startDate,
                                @Size(max = 40) String phone,
                                @Size(min = 1, max = 50) List<String> roleNames) {}

    public record UpdateRequest(@NotBlank @Size(max = 100) String jobTitle,
                                @Size(max = 100) String department,
                                @NotBlank @Size(max = 30) String employmentType,
                                @Size(max = 40) String phone,
                                @Size(max = 50) List<String> roleNames) {}

    public record AccountStatusRequest(@NotNull StaffEmploymentStatus status,
                                       @Size(min = 1, max = 1000) String reason,
                                       LocalDate endDate) {}

    public record Response(UUID id, String employeeNumber, String email, String firstName, String lastName,
                           String jobTitle, String department, String employmentType, StaffEmploymentStatus employmentStatus,
                           LocalDate startDate, LocalDate endDate, String phone, boolean accountActive,
                           List<String> roles) {}

    public record HistoryResponse(UUID id, StaffEmploymentStatus previousStatus,
                                  StaffEmploymentStatus newStatus, String reason, UUID actorUserId,
                                  Instant changedAt) {}
}
