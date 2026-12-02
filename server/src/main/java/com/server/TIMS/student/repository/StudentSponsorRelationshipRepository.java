package com.server.TIMS.student.repository;

import com.server.TIMS.student.domain.SponsorConsentStatus;
import com.server.TIMS.student.domain.StudentSponsorRelationship;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface StudentSponsorRelationshipRepository extends JpaRepository<StudentSponsorRelationship, UUID> {
    Optional<StudentSponsorRelationship> findByInstitutionIdAndStudentIdAndSponsorAccountId(
        UUID institutionId, UUID studentId, UUID sponsorAccountId);
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
        select relationship from StudentSponsorRelationship relationship
        where relationship.institutionId = :institutionId
          and relationship.studentId = :studentId
          and relationship.sponsorAccountId = :sponsorAccountId
        """)
    Optional<StudentSponsorRelationship> findByInstitutionIdAndStudentIdAndSponsorAccountIdForUpdate(
        @Param("institutionId") UUID institutionId,
        @Param("studentId") UUID studentId,
        @Param("sponsorAccountId") UUID sponsorAccountId);
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
        select relationship from StudentSponsorRelationship relationship
        where relationship.id = :id
          and relationship.institutionId = :institutionId
          and relationship.studentId = :studentId
        """)
    Optional<StudentSponsorRelationship> findByIdAndInstitutionIdAndStudentIdForUpdate(
        @Param("id") UUID id, @Param("institutionId") UUID institutionId, @Param("studentId") UUID studentId);
    List<StudentSponsorRelationship> findAllByInstitutionIdAndStudentIdOrderByRequestedAtDesc(
        UUID institutionId, UUID studentId);
    List<StudentSponsorRelationship> findAllByInstitutionIdAndSponsorAccountIdAndConsentStatusOrderByRequestedAtDesc(
        UUID institutionId, UUID sponsorAccountId, SponsorConsentStatus status);
}
