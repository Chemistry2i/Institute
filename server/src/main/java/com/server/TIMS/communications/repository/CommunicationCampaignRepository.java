package com.server.TIMS.communications.repository;

import com.server.TIMS.communications.domain.CommunicationCampaign;
import com.server.TIMS.communications.domain.CommunicationCampaignStatus;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface CommunicationCampaignRepository extends JpaRepository<CommunicationCampaign, UUID> {
    List<CommunicationCampaign> findAllByInstitutionIdOrderByCreatedAtDesc(UUID institutionId);
    Optional<CommunicationCampaign> findByIdAndInstitutionId(UUID id, UUID institutionId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select campaign from CommunicationCampaign campaign where campaign.id = :id and campaign.institutionId = :institutionId")
    Optional<CommunicationCampaign> findByIdAndInstitutionIdForUpdate(
        @Param("id") UUID id, @Param("institutionId") UUID institutionId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
        select campaign from CommunicationCampaign campaign
        where campaign.status = :status and campaign.scheduledAt <= :now
        order by campaign.scheduledAt asc
        """)
    List<CommunicationCampaign> lockDueCampaigns(@Param("status") CommunicationCampaignStatus status,
                                                  @Param("now") Instant now, Pageable pageable);
}
