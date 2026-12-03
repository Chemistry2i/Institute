package com.server.TIMS.internship.repository;

import com.server.TIMS.internship.domain.ResearchProject;
import com.server.TIMS.internship.domain.ResearchProjectStatus;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ResearchProjectRepository extends JpaRepository<ResearchProject, UUID> {
    List<ResearchProject> findAllByInstitutionIdOrderByCreatedAtDesc(UUID institutionId);
    List<ResearchProject> findAllByInstitutionIdAndStudentIdOrderByCreatedAtDesc(
        UUID institutionId, UUID studentId);
    List<ResearchProject> findAllByInstitutionIdAndSupervisorIdOrderByCreatedAtDesc(
        UUID institutionId, UUID supervisorId);
    Optional<ResearchProject> findByIdAndInstitutionId(UUID id, UUID institutionId);
    long countByInstitutionIdAndStatus(UUID institutionId, ResearchProjectStatus status);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select project from ResearchProject project where project.id = :id and project.institutionId = :institutionId")
    Optional<ResearchProject> findByIdAndInstitutionIdForUpdate(
        @Param("id") UUID id, @Param("institutionId") UUID institutionId);
}
