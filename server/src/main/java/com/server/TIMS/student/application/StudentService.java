package com.server.TIMS.student.application;

import com.server.TIMS.audit.application.AuditService;
import com.server.TIMS.academic.repository.ProgrammeRepository;
import com.server.TIMS.security.TenantContext;
import com.server.TIMS.student.api.StudentDtos;
import com.server.TIMS.student.domain.Student;
import com.server.TIMS.student.domain.StudentStatus;
import com.server.TIMS.student.repository.StudentRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
public class StudentService {
    private final StudentRepository students;
    private final ProgrammeRepository programmes;
    private final AuditService auditService;

    public StudentService(StudentRepository students, ProgrammeRepository programmes, AuditService auditService) {
        this.students = students;
        this.programmes = programmes;
        this.auditService = auditService;
    }

    @Transactional
    public StudentDtos.Response create(StudentDtos.CreateRequest request) {
        var institutionId = TenantContext.requireInstitutionId();
        if (students.existsByInstitutionIdAndStudentNumberIgnoreCase(institutionId, request.studentNumber())) {
            throw new IllegalArgumentException("Student number is already in use");
        }
        if (students.existsByInstitutionIdAndEmailIgnoreCase(institutionId, request.email())) {
            throw new IllegalArgumentException("Student email is already in use");
        }
        if (programmes.findByIdAndInstitutionId(request.programmeId(), institutionId).isEmpty()) {
            throw new IllegalArgumentException("Programme not found");
        }
        Student student = new Student(request.studentNumber(), request.firstName(), request.lastName(), request.email(), request.programmeId(), request.admissionYear());
        student.assignInstitutionId(institutionId);
        students.save(student);
        auditService.record(null, "CREATE", "STUDENT", student.getId().toString(), "Student record created");
        return toResponse(student);
    }

    @Transactional(readOnly = true)
    public Page<StudentDtos.Response> search(String query, StudentStatus status, Pageable pageable) {
        var institutionId = TenantContext.requireInstitutionId();
        boolean hasQuery = query != null && !query.isBlank();
        Page<Student> result;
        if (hasQuery && status != null) {
            result = students.searchByStatus(institutionId, status, query, pageable);
        } else if (hasQuery) {
            result = students.search(institutionId, query, pageable);
        } else if (status != null) {
            result = students.findAllByInstitutionIdAndStatus(institutionId, status, pageable);
        } else {
            result = students.findAllByInstitutionId(institutionId, pageable);
        }
        return result.map(this::toResponse);
    }

    @Transactional
    public StudentDtos.Response changeStatus(UUID id, StudentStatus status) {
        Student student = students.findByIdAndInstitutionId(id, TenantContext.requireInstitutionId())
            .orElseThrow(() -> new IllegalArgumentException("Student not found"));
        student.changeStatus(status);
        auditService.record(null, "STATUS_CHANGE", "STUDENT", id.toString(), "Student status changed to " + status);
        return toResponse(student);
    }

    private StudentDtos.Response toResponse(Student student) {
        return new StudentDtos.Response(student.getId(), student.getStudentNumber(), student.getFirstName(), student.getLastName(), student.getEmail(), student.getProgrammeId(), student.getAdmissionYear(), student.getStatus());
    }
}
