package com.server.TIMS.lifecycle.repository;

import com.server.TIMS.lifecycle.domain.ExaminationSession;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ExaminationSessionRepository extends JpaRepository<ExaminationSession, UUID> {
    List<ExaminationSession> findAllByInstitutionIdOrderByStartsOnDesc(UUID institutionId);
    Optional<ExaminationSession> findByIdAndInstitutionId(UUID id, UUID institutionId);
}
