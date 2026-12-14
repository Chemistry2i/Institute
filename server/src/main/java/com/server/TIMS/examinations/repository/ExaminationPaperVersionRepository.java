package com.server.TIMS.examinations.repository;

import com.server.TIMS.examinations.domain.ExaminationModeration;
import com.server.TIMS.examinations.domain.ExaminationPaperVersion;
import com.server.TIMS.examinations.domain.ModerationStatus;
import com.server.TIMS.examinations.domain.PaperVersionStatus;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ExaminationPaperVersionRepository extends JpaRepository<ExaminationPaperVersion, UUID> {
    List<ExaminationPaperVersion> findAllByInstitutionIdAndExaminationPaperIdOrderByVersionNumberDesc(UUID institutionId, UUID examinationPaperId);
    Optional<ExaminationPaperVersion> findByInstitutionIdAndExaminationPaperIdAndVersionNumber(UUID institutionId, UUID examinationPaperId, int versionNumber);
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select v from ExaminationPaperVersion v where v.id = :id and v.institutionId = :institutionId")
    Optional<ExaminationPaperVersion> findByIdAndInstitutionIdForUpdate(@Param("id") UUID id, @Param("institutionId") UUID institutionId);
}
