package com.server.TIMS.enterprise.repository;

import com.server.TIMS.enterprise.domain.AlumniDonation;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@org.springframework.stereotype.Repository("enterpriseAlumniDonationRepository")
public interface AlumniDonationRepository extends JpaRepository<AlumniDonation, UUID> {
    List<AlumniDonation> findAllByInstitutionIdAndAlumniProfileIdOrderByDonationDateDesc(UUID institutionId, UUID alumniProfileId);
    Optional<AlumniDonation> findByIdAndInstitutionId(UUID id, UUID institutionId);
}
