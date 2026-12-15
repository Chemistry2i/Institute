package com.server.TIMS.identity.repository;

import com.server.TIMS.identity.domain.StaffPromotionTransfer;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository("identityStaffPromotionTransferRepository")
public interface StaffPromotionTransferRepository extends JpaRepository<StaffPromotionTransfer, UUID> {
    List<StaffPromotionTransfer> findByInstitutionIdOrderByCreatedAtDesc(UUID institutionId);
    List<StaffPromotionTransfer> findByInstitutionIdAndStatusOrderByCreatedAtDesc(UUID institutionId, String status);
    Optional<StaffPromotionTransfer> findByIdAndInstitutionId(UUID id, UUID institutionId);
}
