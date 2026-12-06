package com.server.TIMS.procurement.api;

import com.server.TIMS.procurement.application.SupplierInvoiceService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/procurement/supplier-invoices")
public class ProcurementInvoiceController {
    private final SupplierInvoiceService service;

    public ProcurementInvoiceController(SupplierInvoiceService service) {
        this.service = service;
    }

    @GetMapping
    @PreAuthorize("hasAnyAuthority('procurement:read', 'finance:read')")
    public List<SupplierInvoiceService.InvoiceResponse> list() {
        return service.list();
    }

    @PostMapping
    @PreAuthorize("hasAnyAuthority('procurement:manage', 'finance:manage')")
    public SupplierInvoiceService.InvoiceResponse submit(@Valid @RequestBody InvoiceRequest request) {
        return service.submit(new SupplierInvoiceService.InvoiceRequest(request.purchaseOrderId(),
            request.invoiceNumber(), request.amount(), request.currency()));
    }

    @PostMapping("/{id}/match")
    @PreAuthorize("hasAnyAuthority('procurement:approve', 'finance:approve')")
    public SupplierInvoiceService.InvoiceResponse match(@PathVariable UUID id) {
        return service.match(id);
    }

    @PostMapping("/{id}/approve-for-payment")
    @PreAuthorize("hasAuthority('finance:approve')")
    public SupplierInvoiceService.InvoiceResponse approve(@PathVariable UUID id) {
        return service.approveForPayment(id);
    }

    @PostMapping("/{id}/settle")
    @PreAuthorize("hasAnyAuthority('finance:approve', 'finance:manage', 'administration:manage')")
    public SupplierInvoiceService.InvoiceResponse settle(@PathVariable UUID id,
            @Valid @RequestBody SettlementRequest request) {
        return service.settle(id, new SupplierInvoiceService.SettlementRequest(
            request.paymentReference(), request.paymentMethod(), request.settlementNote()));
    }

    public record InvoiceRequest(@NotNull UUID purchaseOrderId, @NotBlank @Size(max = 80) String invoiceNumber,
        @NotNull @DecimalMin(value = "0.01") BigDecimal amount, @NotBlank @Pattern(regexp = "[A-Za-z]{3}") String currency) {}

    public record SettlementRequest(@NotBlank @Size(max = 100) String paymentReference,
        @NotBlank @Size(max = 30) String paymentMethod, @Size(max = 500) String settlementNote) {}
}
