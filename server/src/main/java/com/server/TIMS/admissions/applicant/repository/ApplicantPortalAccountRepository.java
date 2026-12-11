package com.server.TIMS.admissions.applicant.repository;

import com.server.TIMS.admissions.applicant.domain.ApplicantPortalAccount;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ApplicantPortalAccountRepository extends JpaRepository<ApplicantPortalAccount, UUID> {
    Optional<ApplicantPortalAccount> findByInstitutionIdAndEmailIgnoreCase(UUID institutionId, String email);
    boolean existsByInstitutionIdAndEmailIgnoreCase(UUID institutionId, String email);
    boolean existsByInstitutionIdAndPhone(UUID institutionId, String phone);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
        select account from ApplicantPortalAccount account
        where account.institutionId = :institutionId and account.phone = :phone
        """)
    List<ApplicantPortalAccount> findForUpdateByInstitutionIdAndPhone(
        @Param("institutionId") UUID institutionId, @Param("phone") String phone);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
        select account from ApplicantPortalAccount account
        where account.institutionId = :institutionId and account.email = :email
        """)
    Optional<ApplicantPortalAccount> findForUpdateByInstitutionIdAndEmail(
        @Param("institutionId") UUID institutionId, @Param("email") String email);
}
