package com.server.TIMS.student.repository;

import com.server.TIMS.student.domain.PersonIdentity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface PersonIdentityRepository extends JpaRepository<PersonIdentity, UUID> {
    java.util.Optional<PersonIdentity> findFirstByInstitutionIdAndEmailIgnoreCaseOrderByCreatedAtAsc(
        UUID institutionId, String email);
}
