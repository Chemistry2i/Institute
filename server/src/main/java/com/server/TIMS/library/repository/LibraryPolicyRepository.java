package com.server.TIMS.library.repository;

import com.server.TIMS.library.domain.LibraryPolicy;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface LibraryPolicyRepository extends JpaRepository<LibraryPolicy, UUID> {
    Optional<LibraryPolicy> findByInstitutionId(UUID institutionId);
}
