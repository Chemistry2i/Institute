package com.server.TIMS.enterprise.repository;

import com.server.TIMS.enterprise.domain.AlumniChapter;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface AlumniChapterRepository extends JpaRepository<AlumniChapter, UUID> {
    List<AlumniChapter> findAllByInstitutionIdOrderByNameAsc(UUID institutionId);
    Optional<AlumniChapter> findByIdAndInstitutionId(UUID id, UUID institutionId);
    boolean existsByInstitutionIdAndNameIgnoreCase(UUID institutionId, String name);
}
