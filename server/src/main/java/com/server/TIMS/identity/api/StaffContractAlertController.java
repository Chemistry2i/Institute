package com.server.TIMS.identity.api;

import com.server.TIMS.identity.domain.StaffContractAlert;
import com.server.TIMS.identity.repository.StaffContractAlertRepository;
import com.server.TIMS.identity.repository.StaffContractRepository;
import com.server.TIMS.security.TenantContext;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/staff")
public class StaffContractAlertController {
    private final StaffContractRepository contracts;
    private final StaffContractAlertRepository alerts;

    public StaffContractAlertController(StaffContractRepository contracts, StaffContractAlertRepository alerts) {
        this.contracts = contracts;
        this.alerts = alerts;
    }

    @PatchMapping("/contracts/{id}/probation")
    @PreAuthorize("hasAuthority('staff:write')")
    public ContractResponse setProbation(@PathVariable UUID id, @Valid @RequestBody ProbationRequest request) {
        var contract = contracts.findByIdAndInstitutionId(id, TenantContext.requireInstitutionId())
            .orElseThrow(() -> new IllegalArgumentException("Staff contract not found"));
        contract.setProbationEndsOn(request.probationEndsOn());
        return new ContractResponse(contract.getId(), contract.getProbationEndsOn());
    }

    @GetMapping("/contracts/alerts")
    @PreAuthorize("hasAuthority('staff:read')")
    public List<AlertResponse> alerts() {
        return alerts.findAllByInstitutionIdOrderByAlertDateAsc(TenantContext.requireInstitutionId()).stream()
            .map(alert -> new AlertResponse(alert.getId(), alert.getContractId(), alert.getAlertType(),
                alert.getAlertDate(), alert.getDeliveredAt()))
            .toList();
    }

    public record ProbationRequest(@NotNull LocalDate probationEndsOn) {}
    public record ContractResponse(UUID id, LocalDate probationEndsOn) {}
    public record AlertResponse(UUID id, UUID contractId, String alertType, LocalDate alertedOn,
                                java.time.Instant createdAt) {}
}
