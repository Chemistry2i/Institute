package com.server.TIMS.identity.repository;

import com.server.TIMS.identity.domain.StaffRoleHistory;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface StaffRoleHistoryRepository extends JpaRepository<StaffRoleHistory, UUID> {
    List<StaffRoleHistory> findAllByInstitutionIdAndAccountIdOrderByChangedAtDesc(
        UUID institutionId, UUID accountId);
}
