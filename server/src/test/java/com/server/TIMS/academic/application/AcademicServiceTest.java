package com.server.TIMS.academic.application;

import com.server.TIMS.academic.api.AcademicDtos;
import com.server.TIMS.academic.domain.CourseUnit;
import com.server.TIMS.academic.domain.Programme;
import com.server.TIMS.academic.repository.AcademicPeriodRepository;
import com.server.TIMS.academic.repository.AcademicUnitRepository;
import com.server.TIMS.academic.repository.CourseUnitRepository;
import com.server.TIMS.academic.repository.ProgrammeRepository;
import com.server.TIMS.audit.application.AuditService;
import com.server.TIMS.security.TenantContext;
import org.junit.jupiter.api.Test;

import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class AcademicServiceTest {
    @Test
    void rejectsCourseForUnknownProgramme() {
        ProgrammeRepository programmes = mock(ProgrammeRepository.class);
        CourseUnitRepository courses = mock(CourseUnitRepository.class);
        AcademicPeriodRepository periods = mock(AcademicPeriodRepository.class);
        UUID institutionId = UUID.randomUUID();
        TenantContext.setInstitutionId(institutionId);
        when(programmes.findByIdAndInstitutionId(org.mockito.ArgumentMatchers.any(), org.mockito.ArgumentMatchers.eq(institutionId)))
            .thenReturn(java.util.Optional.empty());

        AcademicService service = new AcademicService(programmes, courses, periods,
            mock(AcademicUnitRepository.class), mock(AuditService.class));
        var request = new AcademicDtos.CreateCourseRequest("CSC 101", "Introduction to Computing", 4, UUID.randomUUID());

        try {
            assertThatThrownBy(() -> service.createCourse(request))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Programme not found");
        } finally {
            TenantContext.clear();
        }
    }

    @Test
    void updatesCourseDetailsWithoutChangingItsCode() {
        ProgrammeRepository programmes = mock(ProgrammeRepository.class);
        CourseUnitRepository courses = mock(CourseUnitRepository.class);
        UUID institutionId = UUID.randomUUID();
        UUID courseId = UUID.randomUUID();
        UUID programmeId = UUID.randomUUID();
        TenantContext.setInstitutionId(institutionId);
        CourseUnit course = new CourseUnit("CSC 101", "Old title", 3, programmeId);
        when(courses.findByIdAndInstitutionId(courseId, institutionId)).thenReturn(Optional.of(course));
        when(programmes.findByIdAndInstitutionId(programmeId, institutionId))
            .thenReturn(Optional.of(new Programme("BSC", "Computing", "Science", 3, 120, UUID.randomUUID())));
        AcademicService service = new AcademicService(programmes, courses, mock(AcademicPeriodRepository.class),
            mock(AcademicUnitRepository.class), mock(AuditService.class));

        try {
            var updated = service.updateCourse(courseId,
                new AcademicDtos.CreateCourseRequest("CSC 101", "New title", 4, programmeId));

            assertThat(updated.title()).isEqualTo("New title");
            assertThat(updated.creditUnits()).isEqualTo(4);
            assertThat(course.getCode()).isEqualTo("CSC 101");
        } finally {
            TenantContext.clear();
        }
    }

    @Test
    void rejectsChangingCourseUnitCode() {
        ProgrammeRepository programmes = mock(ProgrammeRepository.class);
        CourseUnitRepository courses = mock(CourseUnitRepository.class);
        UUID institutionId = UUID.randomUUID();
        UUID courseId = UUID.randomUUID();
        UUID programmeId = UUID.randomUUID();
        TenantContext.setInstitutionId(institutionId);
        when(courses.findByIdAndInstitutionId(courseId, institutionId))
            .thenReturn(Optional.of(new CourseUnit("CSC 101", "Computing", 3, programmeId)));
        AcademicService service = new AcademicService(programmes, courses, mock(AcademicPeriodRepository.class),
            mock(AcademicUnitRepository.class), mock(AuditService.class));

        try {
            assertThatThrownBy(() -> service.updateCourse(courseId,
                new AcademicDtos.CreateCourseRequest("CSC 102", "Computing", 3, programmeId)))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Course unit codes cannot be changed");
        } finally {
            TenantContext.clear();
        }
    }
}
