package com.server.TIMS.admissions.repository;

import com.server.TIMS.admissions.domain.SupervisorProfile;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface SupervisorProfileRepository extends JpaRepository<SupervisorProfile, UUID> {
    List<SupervisorProfile> findByInstitutionId(UUID institutionId);
    Optional<SupervisorProfile> findByIdAndInstitutionId(UUID id, UUID institutionId);
}
