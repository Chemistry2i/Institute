package com.server.TIMS.identity.repository;

import com.server.TIMS.identity.domain.StaffStatusHistory;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface StaffStatusHistoryRepository extends JpaRepository<StaffStatusHistory, UUID> {
    List<StaffStatusHistory> findAllByInstitutionIdAndAccountIdOrderByChangedAtDesc(UUID institutionId, UUID accountId);
}
