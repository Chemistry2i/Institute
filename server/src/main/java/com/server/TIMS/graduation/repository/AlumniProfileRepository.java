package com.server.TIMS.graduation.repository;

import com.server.TIMS.graduation.domain.AlumniProfile;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@org.springframework.stereotype.Repository("graduationAlumniProfileRepository")
public interface AlumniProfileRepository extends JpaRepository<AlumniProfile, UUID> {
    long countByInstitutionId(UUID institutionId);
    List<AlumniProfile> findAllByInstitutionIdOrderByGraduatedOnDesc(UUID institutionId);
    Optional<AlumniProfile> findByInstitutionIdAndStudentId(UUID institutionId, UUID studentId);
    Optional<AlumniProfile> findByIdAndInstitutionId(UUID id, UUID institutionId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select alumni from GraduationAlumniProfile alumni where alumni.id = :id and alumni.institutionId = :institutionId")
    Optional<AlumniProfile> findByIdAndInstitutionIdForUpdate(
        @Param("id") UUID id, @Param("institutionId") UUID institutionId);
}
