package com.server.TIMS.identity.api;

import com.server.TIMS.identity.domain.StaffLeadershipPosition;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

public final class StaffLeadershipDtos {
    private StaffLeadershipDtos() {}

    public record CreateRequest(@NotNull StaffLeadershipPosition position,
                                UUID academicUnitId,
                                UUID programmeId,
                                UUID campusId,
                                @NotNull LocalDate startsOn,
                                boolean acting,
                                @NotBlank @Size(max = 500) String appointmentReason,
                                @Size(max = 100) String appointmentReference) {}

    public record EndRequest(@NotNull LocalDate endsOn,
                             @NotBlank @Size(max = 500) String reason) {}

    public record CampusOption(UUID id, String code, String name) {}

    public record Response(UUID id,
                           StaffLeadershipPosition position,
                           String scopeType,
                           UUID academicUnitId,
                           String academicUnitName,
                           String academicUnitType,
                           UUID programmeId,
                           String programmeName,
                           UUID campusId,
                           String campusName,
                           LocalDate startsOn,
                           LocalDate endsOn,
                           boolean acting,
                           boolean active,
                           String appointmentReason,
                           String appointmentReference,
                           UUID appointedBy,
                           String appointedByName,
                           Instant appointedAt,
                           UUID endedBy,
                           String endedByName,
                           Instant endedAt,
                           String endReason) {}
}
