package com.server.TIMS.governance.repository;

import com.server.TIMS.governance.domain.AuthorityDelegation;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface AuthorityDelegationRepository extends JpaRepository<AuthorityDelegation, UUID> {
    List<AuthorityDelegation> findAllByInstitutionIdOrderByCreatedAtDesc(UUID institutionId);
    List<AuthorityDelegation> findAllByInstitutionIdAndDelegateAccountIdAndActiveTrueAndStartsOnLessThanEqualAndEndsOnGreaterThanEqual(
        UUID institutionId, UUID delegateAccountId, LocalDate startCheck, LocalDate endCheck);
    Optional<AuthorityDelegation> findByIdAndInstitutionId(UUID id, UUID institutionId);
}
