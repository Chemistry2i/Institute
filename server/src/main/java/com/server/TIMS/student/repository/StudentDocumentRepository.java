package com.server.TIMS.student.repository;

import com.server.TIMS.student.domain.StudentDocument;
import com.server.TIMS.student.domain.StudentDocumentStatus;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;
import java.util.UUID;

public interface StudentDocumentRepository extends JpaRepository<StudentDocument, UUID> {
    long countByInstitutionIdAndStatus(UUID institutionId, StudentDocumentStatus status);
    @Query("""
        select count(document) from StudentDocument document
        where document.institutionId = :institutionId and document.status = :status
          and exists (
              select student.id from Student student
              where student.id = document.studentId and student.institutionId = :institutionId
                and student.programmeId in :programmeIds
          )
        """)
    long countByInstitutionIdAndStatusAndProgrammeIdIn(
        @Param("institutionId") UUID institutionId,
        @Param("status") StudentDocumentStatus status,
        @Param("programmeIds") java.util.Collection<UUID> programmeIds);

    @Query(value = """
        select document.id as id, document.studentId as studentId,
            student.studentNumber as studentNumber,
            concat(student.firstName, ' ', student.lastName) as studentName,
            document.name as name, document.fileName as fileName,
            document.contentType as contentType, document.fileSize as fileSize,
            document.status as status, document.uploadedBy as uploadedBy,
            document.uploadedAt as uploadedAt, document.reviewedBy as reviewedBy,
            document.reviewedAt as reviewedAt, document.reviewNote as reviewNote
        from StudentDocument document
        join Student student on student.id = document.studentId
            and student.institutionId = document.institutionId
        where document.institutionId = :institutionId
          and (:status is null or document.status = :status)
          and (:query is null
            or lower(document.name) like lower(concat('%', :query, '%'))
            or lower(document.fileName) like lower(concat('%', :query, '%'))
            or lower(student.studentNumber) like lower(concat('%', :query, '%'))
            or lower(student.firstName) like lower(concat('%', :query, '%'))
            or lower(student.lastName) like lower(concat('%', :query, '%')))
        """, countQuery = """
        select count(document)
        from StudentDocument document
        join Student student on student.id = document.studentId
            and student.institutionId = document.institutionId
        where document.institutionId = :institutionId
          and (:status is null or document.status = :status)
          and (:query is null
            or lower(document.name) like lower(concat('%', :query, '%'))
            or lower(document.fileName) like lower(concat('%', :query, '%'))
            or lower(student.studentNumber) like lower(concat('%', :query, '%'))
            or lower(student.firstName) like lower(concat('%', :query, '%'))
            or lower(student.lastName) like lower(concat('%', :query, '%')))
        """)
    Page<StudentDocumentQueueProjection> searchQueue(@Param("institutionId") UUID institutionId,
                                                      @Param("status") StudentDocumentStatus status,
                                                      @Param("query") String query, Pageable pageable);

    @Query("""
        select document.id as id, document.studentId as studentId,
            student.studentNumber as studentNumber,
            concat(student.firstName, ' ', student.lastName) as studentName,
            document.name as name, document.fileName as fileName,
            document.contentType as contentType, document.fileSize as fileSize,
            document.status as status, document.uploadedBy as uploadedBy,
            document.uploadedAt as uploadedAt, document.reviewedBy as reviewedBy,
            document.reviewedAt as reviewedAt, document.reviewNote as reviewNote
        from StudentDocument document
        join Student student on student.id = document.studentId
            and student.institutionId = document.institutionId
        where document.institutionId = :institutionId and document.studentId = :studentId
        """)
    Page<StudentDocumentQueueProjection> findStudentDocuments(
        @Param("institutionId") UUID institutionId,
        @Param("studentId") UUID studentId,
        Pageable pageable);

    Optional<StudentDocument> findByIdAndInstitutionId(UUID id, UUID institutionId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select document from StudentDocument document where document.id = :id and document.institutionId = :institutionId")
    Optional<StudentDocument> findByIdAndInstitutionIdForUpdate(@Param("id") UUID id,
                                                                 @Param("institutionId") UUID institutionId);
}
