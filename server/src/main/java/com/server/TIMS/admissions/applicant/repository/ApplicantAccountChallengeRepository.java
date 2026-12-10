package com.server.TIMS.admissions.applicant.repository;

import com.server.TIMS.admissions.applicant.domain.ApplicantAccountChallenge;
import com.server.TIMS.admissions.applicant.domain.ApplicantAccountChallengePurpose;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

public interface ApplicantAccountChallengeRepository extends JpaRepository<ApplicantAccountChallenge, UUID> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<ApplicantAccountChallenge> findTopByInstitutionIdAndAccountIdAndPurposeOrderByCreatedAtDesc(
        UUID institutionId, UUID accountId, ApplicantAccountChallengePurpose purpose);

    @Query("""
        select count(challenge) from ApplicantAccountChallenge challenge, ApplicantPortalAccount account
        where challenge.institutionId = :institutionId
          and challenge.accountId = account.id
          and account.phone = :phone
          and challenge.purpose = :purpose
          and challenge.createdAt >= :createdAfter
        """)
    long countByPhoneAndPurposeSince(@Param("institutionId") UUID institutionId,
        @Param("phone") String phone, @Param("purpose") ApplicantAccountChallengePurpose purpose,
        @Param("createdAfter") Instant createdAfter);
}
