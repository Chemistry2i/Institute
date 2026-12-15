package com.server.TIMS.enterprise.repository;

import com.server.TIMS.enterprise.domain.AlumniChapterMembership;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface AlumniChapterMembershipRepository extends JpaRepository<AlumniChapterMembership, UUID> {
    List<AlumniChapterMembership> findAllByInstitutionIdAndChapterIdOrderByJoinedAtDesc(UUID institutionId, UUID chapterId);
    long countByInstitutionIdAndChapterId(UUID institutionId, UUID chapterId);
    boolean existsByChapterIdAndAlumniProfileId(UUID chapterId, UUID alumniProfileId);
}
