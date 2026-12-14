package com.server.TIMS.examinations.repository;

import com.server.TIMS.examinations.domain.ExaminationModeration;
import com.server.TIMS.examinations.domain.ModerationStatus;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ExaminationModerationRepository extends JpaRepository<ExaminationModeration, UUID> {
    List<ExaminationModeration> findAllByInstitutionIdAndExaminationPaperIdOrderByCreatedAtDesc(UUID institutionId, UUID examinationPaperId);
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select m from ExaminationModeration m where m.id = :id and m.institutionId = :institutionId")
    Optional<ExaminationModeration> findByIdAndInstitutionIdForUpdate(@Param("id") UUID id, @Param("institutionId") UUID institutionId);
}
