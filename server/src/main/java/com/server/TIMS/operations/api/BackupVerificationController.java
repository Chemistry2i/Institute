package com.server.TIMS.operations.api;

import com.server.TIMS.operations.application.BackupVerificationAutomation;
import com.server.TIMS.operations.domain.BackupVerificationRun;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/administration/backup-verification")
public class BackupVerificationController {
    private final BackupVerificationAutomation automation;

    public BackupVerificationController(BackupVerificationAutomation automation) {
        this.automation = automation;
    }

    @GetMapping
    @PreAuthorize("hasAuthority('administration:read')")
    public List<BackupVerificationRun> recentRuns() {
        return automation.recentRuns();
    }
}
