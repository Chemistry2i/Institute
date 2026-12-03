package com.server.TIMS.graduation.repository;

import com.server.TIMS.graduation.domain.AlumniEngagement;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface AlumniEngagementRepository extends JpaRepository<AlumniEngagement, UUID> {
    List<AlumniEngagement> findAllByInstitutionIdAndAlumniIdOrderByOccurredOnDesc(
        UUID institutionId, UUID alumniId);
}
