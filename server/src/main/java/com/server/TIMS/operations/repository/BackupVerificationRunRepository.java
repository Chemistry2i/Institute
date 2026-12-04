package com.server.TIMS.operations.repository;

import com.server.TIMS.operations.domain.BackupVerificationRun;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface BackupVerificationRunRepository extends JpaRepository<BackupVerificationRun, UUID> {
    List<BackupVerificationRun> findTop20ByOrderByVerifiedAtDesc();
}
