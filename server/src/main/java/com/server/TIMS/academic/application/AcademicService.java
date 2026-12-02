package com.server.TIMS.academic.application;

import com.server.TIMS.academic.api.AcademicDtos;
import com.server.TIMS.academic.domain.AcademicPeriod;
import com.server.TIMS.academic.domain.CourseUnit;
import com.server.TIMS.academic.domain.Programme;
import com.server.TIMS.academic.repository.AcademicPeriodRepository;
import com.server.TIMS.academic.repository.CourseUnitRepository;
import com.server.TIMS.academic.repository.ProgrammeRepository;
import com.server.TIMS.audit.application.AuditService;
import com.server.TIMS.security.TenantContext;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
public class AcademicService {
    private final ProgrammeRepository programmes;
    private final CourseUnitRepository courses;
    private final AcademicPeriodRepository periods;
    private final AuditService auditService;

    public AcademicService(ProgrammeRepository programmes, CourseUnitRepository courses, AcademicPeriodRepository periods, AuditService auditService) {
        this.programmes = programmes;
        this.courses = courses;
        this.periods = periods;
        this.auditService = auditService;
    }

    @Transactional
    public AcademicDtos.ProgrammeResponse createProgramme(AcademicDtos.CreateProgrammeRequest request) {
        var institutionId = TenantContext.requireInstitutionId();
        if (programmes.existsByInstitutionIdAndCodeIgnoreCase(institutionId, request.code())) {
            throw new IllegalArgumentException("Programme code is already in use");
        }
        Programme programme = new Programme(request.code(), request.name(), request.faculty(), request.durationYears(), request.totalCredits());
        programme.assignInstitutionId(institutionId);
        programmes.save(programme);
        auditService.record(null, "CREATE", "PROGRAMME", programme.getId().toString(), "Programme created");
        return toResponse(programme);
    }

    @Transactional(readOnly = true)
    public List<AcademicDtos.ProgrammeResponse> programmes() {
        return programmes.findAllByInstitutionId(TenantContext.requireInstitutionId()).stream().map(this::toResponse).toList();
    }

    @Transactional
    public AcademicDtos.CourseResponse createCourse(AcademicDtos.CreateCourseRequest request) {
        var institutionId = TenantContext.requireInstitutionId();
        if (courses.existsByInstitutionIdAndCodeIgnoreCase(institutionId, request.code())) {
            throw new IllegalArgumentException("Course unit code is already in use");
        }
        if (programmes.findByIdAndInstitutionId(request.programmeId(), institutionId).isEmpty()) {
            throw new IllegalArgumentException("Programme not found");
        }
        CourseUnit course = new CourseUnit(request.code(), request.title(), request.creditUnits(), request.programmeId());
        course.assignInstitutionId(institutionId);
        courses.save(course);
        auditService.record(null, "CREATE", "COURSE_UNIT", course.getId().toString(), "Course unit created");
        return toResponse(course);
    }

    @Transactional(readOnly = true)
    public List<AcademicDtos.CourseResponse> courses(UUID programmeId) {
        var institutionId = TenantContext.requireInstitutionId();
        return courses.findAllByInstitutionId(institutionId).stream()
            .filter(course -> programmeId == null || programmeId.equals(course.getProgrammeId()))
            .map(this::toResponse).toList();
    }

    @Transactional
    public AcademicDtos.PeriodResponse createPeriod(AcademicDtos.CreatePeriodRequest request) {
        var institutionId = TenantContext.requireInstitutionId();
        if (periods.existsByInstitutionIdAndAcademicYearAndSemester(institutionId, request.academicYear(), request.semester())) {
            throw new IllegalArgumentException("Academic period already exists");
        }
        AcademicPeriod period = new AcademicPeriod(request.academicYear(), request.semester(), request.startsOn(), request.endsOn(), request.active());
        period.assignInstitutionId(institutionId);
        periods.save(period);
        auditService.record(null, "CREATE", "ACADEMIC_PERIOD", period.getId().toString(), "Academic period created");
        return toResponse(period);
    }

    @Transactional(readOnly = true)
    public List<AcademicDtos.PeriodResponse> periods() {
        return periods.findAllByInstitutionId(TenantContext.requireInstitutionId()).stream().map(this::toResponse).toList();
    }

    private AcademicDtos.ProgrammeResponse toResponse(Programme programme) {
        return new AcademicDtos.ProgrammeResponse(programme.getId(), programme.getCode(), programme.getName(), programme.getFaculty(), programme.getDurationYears(), programme.getTotalCredits(), programme.isActive());
    }

    private AcademicDtos.CourseResponse toResponse(CourseUnit course) {
        return new AcademicDtos.CourseResponse(course.getId(), course.getCode(), course.getTitle(), course.getCreditUnits(), course.getProgrammeId(), course.isActive());
    }

    private AcademicDtos.PeriodResponse toResponse(AcademicPeriod period) {
        return new AcademicDtos.PeriodResponse(period.getId(), period.getAcademicYear(), period.getSemester(), period.getStartsOn(), period.getEndsOn(), period.isActive());
    }
}
