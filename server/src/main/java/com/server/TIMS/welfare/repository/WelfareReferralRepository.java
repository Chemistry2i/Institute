package com.server.TIMS.welfare.repository;

import com.server.TIMS.welfare.domain.WelfareReferral;
import com.server.TIMS.welfare.domain.WelfareReferralStatus;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface WelfareReferralRepository extends JpaRepository<WelfareReferral, UUID> {
    List<WelfareReferral> findAllByInstitutionIdOrderByCreatedAtDesc(UUID institutionId);
    List<WelfareReferral> findAllByInstitutionIdAndCaseIdInOrderByCreatedAtDesc(
        UUID institutionId, List<UUID> caseIds);
    long countByInstitutionIdAndStatus(UUID institutionId, WelfareReferralStatus status);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select referral from WelfareReferral referral where referral.id = :id and referral.institutionId = :institutionId")
    Optional<WelfareReferral> findByIdAndInstitutionIdForUpdate(
        @Param("id") UUID id, @Param("institutionId") UUID institutionId);
}
