package com.server.TIMS.identity.api;

import com.server.TIMS.identity.application.StaffSelfServiceService;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping("/staff/me")
@PreAuthorize("isAuthenticated()")
public class StaffSelfServiceController {
    private final StaffSelfServiceService selfService;

    public StaffSelfServiceController(StaffSelfServiceService selfService) {
        this.selfService = selfService;
    }

    @GetMapping
    public StaffSelfServiceService.SelfServiceResponse overview() {
        return selfService.overview();
    }

    @GetMapping("/payslips/{runId}")
    public ResponseEntity<byte[]> payslip(@PathVariable UUID runId) {
        var payslip = selfService.payslip(runId);
        return ResponseEntity.ok().contentType(MediaType.APPLICATION_PDF)
            .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + payslip.fileName() + "\"")
            .body(payslip.content());
    }
}
