package com.server.TIMS.student.repository;

import com.server.TIMS.student.domain.Student;
import com.server.TIMS.student.domain.StudentStatus;
import com.server.TIMS.registration.domain.RegistrationStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;
import java.util.List;
import java.util.UUID;

public interface StudentRepository extends JpaRepository<Student, UUID> {
    interface StatusCountProjection {
        StudentStatus getStatus();
        long getTotal();
    }
    interface FacultyCountProjection {
        String getFaculty();
        long getStudents();
    }

    Optional<Student> findByStudentNumberIgnoreCaseAndInstitutionId(String studentNumber, UUID institutionId);
    Optional<Student> findByEmailIgnoreCaseAndInstitutionId(String email, UUID institutionId);
    Optional<Student> findByIdAndInstitutionId(UUID id, UUID institutionId);
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select student from Student student where student.id = :id and student.institutionId = :institutionId")
    Optional<Student> findByIdAndInstitutionIdForUpdate(@Param("id") UUID id, @Param("institutionId") UUID institutionId);
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
        select student from Student student
        where student.institutionId = :institutionId and student.accountId = :accountId
        """)
    Optional<Student> findByInstitutionIdAndAccountIdForUpdate(
        @Param("institutionId") UUID institutionId, @Param("accountId") UUID accountId);
    boolean existsByInstitutionIdAndStudentNumberIgnoreCase(UUID institutionId, String studentNumber);
    boolean existsByInstitutionIdAndEmailIgnoreCase(UUID institutionId, String email);
    boolean existsByInstitutionIdAndAccountId(UUID institutionId, UUID accountId);
    boolean existsByIdAndInstitutionId(UUID id, UUID institutionId);
    Optional<Student> findByInstitutionIdAndAccountId(UUID institutionId, UUID accountId);
    List<Student> findAllByInstitutionIdAndProgrammeIdAndAdmissionYear(
        UUID institutionId, UUID programmeId, int admissionYear);
    List<Student> findAllByInstitutionIdAndIdIn(UUID institutionId, java.util.Collection<UUID> ids);
    List<Student> findAllByInstitutionIdAndIdInAndProgrammeId(
        UUID institutionId, java.util.Collection<UUID> ids, UUID programmeId);
    long countByInstitutionId(UUID institutionId);
    long countByInstitutionIdAndCampusId(UUID institutionId, UUID campusId);
    long countByInstitutionIdAndProgrammeId(UUID institutionId, UUID programmeId);
    @Query("""
        select count(student) from Student student
        where student.institutionId = :institutionId and student.programmeId in :programmeIds
        """)
    long countByInstitutionIdAndProgrammeIdIn(
        @Param("institutionId") UUID institutionId, @Param("programmeIds") java.util.Collection<UUID> programmeIds);
    @Query("""
        select student.status as status, count(student) as total
        from Student student
        where student.institutionId = :institutionId and student.programmeId in :programmeIds
        group by student.status
        """)
    List<StatusCountProjection> countStatusesByInstitutionIdAndProgrammeIdIn(
        @Param("institutionId") UUID institutionId, @Param("programmeIds") java.util.Collection<UUID> programmeIds);
    @Query("""
        select count(student) from Student student
        where student.institutionId = :institutionId and student.accountId is null
          and student.programmeId in :programmeIds
        """)
    long countUnlinkedByInstitutionIdAndProgrammeIdIn(
        @Param("institutionId") UUID institutionId, @Param("programmeIds") java.util.Collection<UUID> programmeIds);
    @Query("""
        select count(student) from Student student
        where student.institutionId = :institutionId and student.campusId = :campusId
          and student.programmeId in :programmeIds
        """)
    long countByInstitutionIdAndCampusIdAndProgrammeIdIn(
        @Param("institutionId") UUID institutionId, @Param("campusId") UUID campusId,
        @Param("programmeIds") java.util.Collection<UUID> programmeIds);
    @Query("""
        select count(distinct student.campusId) from Student student
        where student.institutionId = :institutionId and student.campusId is not null
          and student.programmeId in :programmeIds
        """)
    long countDistinctCampusesByInstitutionIdAndProgrammeIdIn(
        @Param("institutionId") UUID institutionId, @Param("programmeIds") java.util.Collection<UUID> programmeIds);
    long countByInstitutionIdAndAccountIdIsNull(UUID institutionId);
    List<Student> findAllByInstitutionId(UUID institutionId);
    @Query("""
        select programme.faculty as faculty, count(distinct student.id) as students
        from Student student, Programme programme
        where student.institutionId = :institutionId
          and programme.institutionId = :institutionId
          and student.programmeId = programme.id
          and (:academicPeriodId is null or exists (
              select registration.id from CourseRegistration registration
              where registration.institutionId = :institutionId
                and registration.studentId = student.id
                and registration.academicPeriodId = :academicPeriodId
                and registration.status = :registeredStatus
          ))
        group by programme.faculty
        order by programme.faculty
        """)
    List<FacultyCountProjection> facultyTotals(
        @Param("institutionId") UUID institutionId,
        @Param("academicPeriodId") UUID academicPeriodId,
        @Param("registeredStatus") RegistrationStatus registeredStatus);
    @Query("""
        select student.status as status, count(student) as total
        from Student student
        where student.institutionId = :institutionId
        group by student.status
        """)
    List<StatusCountProjection> countStatusesByInstitutionId(@Param("institutionId") UUID institutionId);
    Page<Student> findAllByInstitutionId(UUID institutionId, Pageable pageable);
    Page<Student> findAllByInstitutionIdAndStatus(UUID institutionId, StudentStatus status, Pageable pageable);
    @Query("""
        select student from Student student
        where student.institutionId = :institutionId
          and (lower(student.studentNumber) like lower(concat('%', :query, '%'))
            or lower(student.firstName) like lower(concat('%', :query, '%'))
            or lower(student.lastName) like lower(concat('%', :query, '%')))
        """)
    Page<Student> search(@Param("institutionId") UUID institutionId, @Param("query") String query, Pageable pageable);

    @Query("""
        select student from Student student
        where student.institutionId = :institutionId
          and student.status = :status
          and (lower(student.studentNumber) like lower(concat('%', :query, '%'))
            or lower(student.firstName) like lower(concat('%', :query, '%'))
            or lower(student.lastName) like lower(concat('%', :query, '%')))
        """)
    Page<Student> searchByStatus(@Param("institutionId") UUID institutionId, @Param("status") StudentStatus status,
                                 @Param("query") String query, Pageable pageable);

    @Query("""
        select student from Student student
        where student.institutionId = :institutionId
          and (:query is null
            or lower(student.studentNumber) like lower(concat('%', :query, '%'))
            or lower(student.firstName) like lower(concat('%', :query, '%'))
            or lower(student.lastName) like lower(concat('%', :query, '%'))
            or lower(student.email) like lower(concat('%', :query, '%')))
          and (:status is null or student.status = :status)
          and (:programmeId is null or student.programmeId = :programmeId)
          and (:campusId is null or student.campusId = :campusId)
          and (:admissionYear is null or student.admissionYear = :admissionYear)
        """)
    Page<Student> searchFiltered(@Param("institutionId") UUID institutionId,
                                 @Param("query") String query,
                                 @Param("status") StudentStatus status,
                                 @Param("programmeId") UUID programmeId,
                                 @Param("campusId") UUID campusId,
                                 @Param("admissionYear") Integer admissionYear,
                                 Pageable pageable);

    @Query("""
        select student from Student student
        where student.institutionId = :institutionId
          and (:query is null
            or lower(student.studentNumber) like lower(concat('%', :query, '%'))
            or lower(student.firstName) like lower(concat('%', :query, '%'))
            or lower(student.lastName) like lower(concat('%', :query, '%'))
            or lower(student.email) like lower(concat('%', :query, '%')))
          and (:status is null or student.status = :status)
          and (:programmeId is null or student.programmeId = :programmeId)
          and (:campusId is null or student.campusId = :campusId)
          and (:admissionYear is null or student.admissionYear = :admissionYear)
          and (:cursorStudentNumber is null or student.studentNumber > :cursorStudentNumber
            or (student.studentNumber = :cursorStudentNumber and student.id > :cursorId))
        order by student.studentNumber asc, student.id asc
        """)
    List<Student> searchFilteredCursor(@Param("institutionId") UUID institutionId,
                                       @Param("query") String query,
                                       @Param("status") StudentStatus status,
                                       @Param("programmeId") UUID programmeId,
                                       @Param("campusId") UUID campusId,
                                       @Param("admissionYear") Integer admissionYear,
                                       @Param("cursorStudentNumber") String cursorStudentNumber,
                                       @Param("cursorId") UUID cursorId,
                                       Pageable pageable);

    @Query(value = """
        select student.* from students student
        where student.institution_id = :institutionId
          and (:query is null or match(student.student_number, student.first_name, student.last_name, student.email)
            against (:query in natural language mode) > 0)
          and (:status is null or student.status = :status)
          and (:programmeId is null or student.programme_id = :programmeId)
          and (:campusId is null or student.campus_id = :campusId)
          and (:admissionYear is null or student.admission_year = :admissionYear)
          and (:restricted = false or student.programme_id in (:allowedProgrammeIds))
        order by student.student_number asc, student.id asc
        """,
        countQuery = """
        select count(*) from students student
        where student.institution_id = :institutionId
          and (:query is null or match(student.student_number, student.first_name, student.last_name, student.email)
            against (:query in natural language mode) > 0)
          and (:status is null or student.status = :status)
          and (:programmeId is null or student.programme_id = :programmeId)
          and (:campusId is null or student.campus_id = :campusId)
          and (:admissionYear is null or student.admission_year = :admissionYear)
          and (:restricted = false or student.programme_id in (:allowedProgrammeIds))
        """,
        nativeQuery = true)
    Page<Student> searchFilteredFullText(@Param("institutionId") String institutionId,
                                         @Param("query") String query,
                                         @Param("status") String status,
                                         @Param("programmeId") String programmeId,
                                         @Param("campusId") String campusId,
                                         @Param("admissionYear") Integer admissionYear,
                                         @Param("restricted") boolean restricted,
                                         @Param("allowedProgrammeIds") java.util.Collection<String> allowedProgrammeIds,
                                         Pageable pageable);

    @Query(value = """
        select student.* from students student
        where student.institution_id = :institutionId
          and match(student.student_number, student.first_name, student.last_name, student.email)
            against (:query in natural language mode) > 0
          and (:status is null or student.status = :status)
          and (:programmeId is null or student.programme_id = :programmeId)
          and (:campusId is null or student.campus_id = :campusId)
          and (:admissionYear is null or student.admission_year = :admissionYear)
          and (:restricted = false or student.programme_id in (:allowedProgrammeIds))
          and (:cursorStudentNumber is null or student.student_number > :cursorStudentNumber
            or (student.student_number = :cursorStudentNumber and student.id > :cursorId))
        order by student.student_number asc, student.id asc
        """, nativeQuery = true)
    List<Student> searchFilteredCursorFullText(@Param("institutionId") String institutionId,
                                               @Param("query") String query,
                                               @Param("status") String status,
                                               @Param("programmeId") String programmeId,
                                               @Param("campusId") String campusId,
                                               @Param("admissionYear") Integer admissionYear,
                                               @Param("restricted") boolean restricted,
                                               @Param("allowedProgrammeIds") java.util.Collection<String> allowedProgrammeIds,
                                               @Param("cursorStudentNumber") String cursorStudentNumber,
                                               @Param("cursorId") String cursorId,
                                               Pageable pageable);

    @Query("""
        select student from Student student
        where student.institutionId = :institutionId
          and student.programmeId in :allowedProgrammeIds
          and (:query is null
            or lower(student.studentNumber) like lower(concat('%', :query, '%'))
            or lower(student.firstName) like lower(concat('%', :query, '%'))
            or lower(student.lastName) like lower(concat('%', :query, '%'))
            or lower(student.email) like lower(concat('%', :query, '%')))
          and (:status is null or student.status = :status)
          and (:programmeId is null or student.programmeId = :programmeId)
          and (:campusId is null or student.campusId = :campusId)
          and (:admissionYear is null or student.admissionYear = :admissionYear)
        """)
    Page<Student> searchFilteredScoped(@Param("institutionId") UUID institutionId,
                                       @Param("allowedProgrammeIds") java.util.Collection<UUID> allowedProgrammeIds,
                                       @Param("query") String query,
                                       @Param("status") StudentStatus status,
                                       @Param("programmeId") UUID programmeId,
                                       @Param("campusId") UUID campusId,
                                       @Param("admissionYear") Integer admissionYear,
                                       Pageable pageable);

    @Query("""
        select student from Student student
        where student.institutionId = :institutionId
          and student.programmeId in :allowedProgrammeIds
          and (:query is null
            or lower(student.studentNumber) like lower(concat('%', :query, '%'))
            or lower(student.firstName) like lower(concat('%', :query, '%'))
            or lower(student.lastName) like lower(concat('%', :query, '%'))
            or lower(student.email) like lower(concat('%', :query, '%')))
          and (:status is null or student.status = :status)
          and (:programmeId is null or student.programmeId = :programmeId)
          and (:campusId is null or student.campusId = :campusId)
          and (:admissionYear is null or student.admissionYear = :admissionYear)
          and (:cursorStudentNumber is null or student.studentNumber > :cursorStudentNumber
            or (student.studentNumber = :cursorStudentNumber and student.id > :cursorId))
        order by student.studentNumber asc, student.id asc
        """)
    List<Student> searchFilteredScopedCursor(@Param("institutionId") UUID institutionId,
                                             @Param("allowedProgrammeIds") java.util.Collection<UUID> allowedProgrammeIds,
                                             @Param("query") String query,
                                             @Param("status") StudentStatus status,
                                             @Param("programmeId") UUID programmeId,
                                             @Param("campusId") UUID campusId,
                                             @Param("admissionYear") Integer admissionYear,
                                             @Param("cursorStudentNumber") String cursorStudentNumber,
                                             @Param("cursorId") UUID cursorId,
                                             Pageable pageable);
}
