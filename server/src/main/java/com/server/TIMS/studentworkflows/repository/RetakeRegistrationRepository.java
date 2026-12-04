package com.server.TIMS.studentworkflows.repository;

import com.server.TIMS.studentworkflows.domain.RetakeRegistration;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface RetakeRegistrationRepository extends JpaRepository<RetakeRegistration, UUID> {
    List<RetakeRegistration> findByInstitutionIdOrderByCreatedAtDesc(UUID institutionId);
    List<RetakeRegistration> findByInstitutionIdAndStudentIdOrderByCreatedAtDesc(UUID institutionId, UUID studentId);
    Optional<RetakeRegistration> findByIdAndInstitutionId(UUID id, UUID institutionId);
}
