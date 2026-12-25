package com.server.TIMS.enterprise.repository;

import com.server.TIMS.enterprise.domain.AlumniProfile;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.UUID;

@org.springframework.stereotype.Repository("enterpriseAlumniProfileRepository")
public interface AlumniProfileRepository extends JpaRepository<AlumniProfile, UUID> {
    java.util.Optional<AlumniProfile> findByIdAndInstitutionId(UUID id, UUID institutionId);
    java.util.Optional<AlumniProfile> findByInstitutionIdAndStudentId(UUID institutionId, UUID studentId);
    List<AlumniProfile> findByInstitutionIdOrderByGraduationYearDesc(UUID institutionId);
    java.util.Optional<AlumniProfile> findByInstitutionIdAndEmailIgnoreCase(UUID institutionId, String email);
    List<AlumniProfile> findByInstitutionIdAndMentorshipOptInTrueOrderByGraduationYearDesc(UUID institutionId);
}
