package com.server.TIMS.student.api;

import com.server.TIMS.finance.api.FinanceDtos;
import com.server.TIMS.student.application.StudentFinanceSelfService;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/students/me")
public class StudentFinanceSelfServiceController {
    private final StudentFinanceSelfService selfService;

    public StudentFinanceSelfServiceController(StudentFinanceSelfService selfService) {
        this.selfService = selfService;
    }

    @GetMapping("/finance-statement")
    @PreAuthorize("hasAuthority('finance:self:read')")
    public FinanceDtos.AccountStatement statement(@RequestParam String currency) {
        return selfService.myStatement(currency);
    }

    @GetMapping("/finance-receipts")
    @PreAuthorize("hasAuthority('finance:self:read')")
    public List<FinanceDtos.PaymentResponse> receipts() {
        return selfService.myReceipts();
    }

    @GetMapping("/finance-invoices")
    @PreAuthorize("hasAuthority('finance:self:read')")
    public List<FinanceDtos.InvoiceResponse> invoices() {
        return selfService.myOutstandingInvoices();
    }

    @PostMapping("/finance-invoices/{invoiceId}/checkout")
    @PreAuthorize("hasAuthority('finance:self:read')")
    public FinanceDtos.StudentInvoiceCheckoutResponse startInvoiceCheckout(@PathVariable UUID invoiceId) {
        return selfService.startInvoiceCheckout(invoiceId);
    }

    @PostMapping("/finance-payments/verify")
    @PreAuthorize("hasAuthority('finance:self:read')")
    public FinanceDtos.StudentInvoicePaymentVerificationResponse verifyInvoicePayment(
        @Valid @RequestBody FinanceDtos.StudentInvoicePaymentVerificationRequest request) {
        return selfService.verifyInvoicePayment(request);
    }
}
