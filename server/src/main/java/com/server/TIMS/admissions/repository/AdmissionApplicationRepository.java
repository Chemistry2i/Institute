package com.server.TIMS.admissions.repository;

import com.server.TIMS.admissions.domain.AdmissionApplication;
import com.server.TIMS.admissions.domain.AdmissionDocumentStatus;
import com.server.TIMS.admissions.domain.AdmissionStage;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface AdmissionApplicationRepository extends JpaRepository<AdmissionApplication, UUID>, JpaSpecificationExecutor<AdmissionApplication> {
    Optional<AdmissionApplication> findByReference(String reference);
    boolean existsByReference(String reference);

    @Query("""
        select distinct application from AdmissionApplication application
        left join application.choices choice
        where (:query is null or
            lower(application.reference) like lower(concat('%', :query, '%')) or
            lower(application.firstName) like lower(concat('%', :query, '%')) or
            lower(application.lastName) like lower(concat('%', :query, '%')) or
            lower(application.email) like lower(concat('%', :query, '%')) or
            lower(choice.programme.name) like lower(concat('%', :query, '%')))
          and (:stage is null or application.stage = :stage)
          and (:intake is null or application.intake = :intake)
          and (:programmeId is null or choice.programme.id = :programmeId)
          and (:queue is null
            or (:queue = 'REVIEW' and application.stage in (
                com.server.TIMS.admissions.domain.AdmissionStage.SUBMITTED,
                com.server.TIMS.admissions.domain.AdmissionStage.SCREENING,
                com.server.TIMS.admissions.domain.AdmissionStage.FACULTY_REVIEW))
            or (:queue = 'DOCUMENTS' and (application.stage = com.server.TIMS.admissions.domain.AdmissionStage.DOCUMENTS_PENDING
                or exists (select document.id from AdmissionDocument document
                    where document.application = application and document.required = true
                    and document.status <> :verifiedStatus)))
            or (:queue = 'OFFERS' and application.stage in (
                com.server.TIMS.admissions.domain.AdmissionStage.APPROVED,
                com.server.TIMS.admissions.domain.AdmissionStage.OFFER_ISSUED,
                com.server.TIMS.admissions.domain.AdmissionStage.ACCEPTED,
                com.server.TIMS.admissions.domain.AdmissionStage.WAITLISTED,
                com.server.TIMS.admissions.domain.AdmissionStage.DECLINED))
            or (:queue = 'MATRICULATION' and application.stage in (
                com.server.TIMS.admissions.domain.AdmissionStage.ACCEPTED,
                com.server.TIMS.admissions.domain.AdmissionStage.ENROLLED)))
        """)
    Page<AdmissionApplication> search(@Param("query") String query, @Param("stage") AdmissionStage stage,
                                     @Param("intake") String intake, @Param("programmeId") UUID programmeId,
                                     @Param("queue") String queue,
                                     @Param("verifiedStatus") AdmissionDocumentStatus verifiedStatus, Pageable pageable);

    long countByStage(AdmissionStage stage);
    long countByIntake(String intake);
    List<AdmissionApplication> findAllByOrderByCreatedAtDesc();

    @Query("select count(distinct application.id) from AdmissionApplication application join application.choices choice where application.intake = :intake and choice.programme.id = :programmeId")
    long countByIntakeAndProgramme(@Param("intake") String intake, @Param("programmeId") UUID programmeId);
}
