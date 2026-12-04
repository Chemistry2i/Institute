package com.server.TIMS.accommodation.api;

import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public final class AccommodationExtensionDtos {
    private AccommodationExtensionDtos() {}

    public record InventoryItemRequest(@NotBlank @Size(max = 120) String item,
                                       @NotBlank @Pattern(regexp = "GOOD|DAMAGED|MISSING") String condition,
                                       @Size(max = 500) String notes) {}
    public record DamageChargeRequest(@NotBlank @Size(max = 120) String item,
                                      @NotBlank @Size(max = 500) String description,
                                      @NotNull @DecimalMin("0.01") @Digits(integer = 14, fraction = 2)
                                      BigDecimal amount,
                                      @NotBlank @Pattern(regexp = "[A-Za-z]{3}") String currency) {}
    public record InspectionRequest(@NotBlank @Pattern(regexp = "CHECK_IN|CHECK_OUT") String inspectionType,
                                    @NotNull @Size(min = 1, max = 100)
                                    List<@NotNull @Valid InventoryItemRequest> inventory,
                                    @Size(max = 100) List<@NotNull @Valid DamageChargeRequest> damageCharges) {}
    public record InspectionResponse(UUID id, UUID allocationId, String inspectionType,
                                     String checklistJson, UUID inspectedBy, Instant inspectedAt) {}
}
