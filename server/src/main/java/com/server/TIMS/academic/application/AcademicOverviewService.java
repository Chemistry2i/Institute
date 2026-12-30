package com.server.TIMS.academic.application;

import com.server.TIMS.academic.api.AcademicDtos;
import com.server.TIMS.academic.domain.AcademicUnitType;
import com.server.TIMS.academic.repository.AcademicUnitRepository;
import com.server.TIMS.academic.repository.CourseUnitRepository;
import com.server.TIMS.academic.repository.ProgrammeRepository;
import com.server.TIMS.institution.repository.CampusRepository;
import com.server.TIMS.institution.repository.InstitutionRepository;
import com.server.TIMS.security.TenantContext;
import com.server.TIMS.student.repository.StudentRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
public class AcademicOverviewService {
    private final AcademicUnitRepository units;
    private final ProgrammeRepository programmes;
    private final CourseUnitRepository courseUnits;
    private final CampusRepository campuses;
    private final StudentRepository students;
    private final InstitutionRepository institutions;

    public AcademicOverviewService(AcademicUnitRepository units, ProgrammeRepository programmes,
                                   CourseUnitRepository courseUnits, CampusRepository campuses,
                                   StudentRepository students, InstitutionRepository institutions) {
        this.units = units;
        this.programmes = programmes;
        this.courseUnits = courseUnits;
        this.campuses = campuses;
        this.students = students;
        this.institutions = institutions;
    }

    @Transactional(readOnly = true)
    public AcademicDtos.InstitutionOverviewResponse currentInstitutionOverview() {
        UUID institutionId = TenantContext.requireInstitutionId();
        var institution = institutions.findById(institutionId)
            .orElseThrow(() -> new IllegalStateException("Current institution is unavailable"));
        return new AcademicDtos.InstitutionOverviewResponse(
            institution.getName(),
            institution.getCode(),
            students.countByInstitutionId(institutionId),
            campuses.countByInstitutionId(institutionId),
            units.countByInstitutionIdAndTypeIn(
                institutionId, java.util.List.of(AcademicUnitType.FACULTY, AcademicUnitType.SCHOOL)),
            units.countByInstitutionIdAndType(institutionId, AcademicUnitType.DEPARTMENT),
            programmes.countByInstitutionId(institutionId),
            courseUnits.countByInstitutionId(institutionId));
    }
}
