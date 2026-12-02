package com.server.TIMS.student.api;

import com.server.TIMS.finance.api.FinanceDtos;
import com.server.TIMS.student.application.StudentFinanceSelfService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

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
}
