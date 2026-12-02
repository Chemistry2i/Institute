package com.server.TIMS.student.application;

import com.server.TIMS.academic.domain.AcademicPeriod;
import com.server.TIMS.academic.domain.CourseUnit;
import com.server.TIMS.academic.domain.Semester;
import com.server.TIMS.academic.repository.AcademicPeriodRepository;
import com.server.TIMS.academic.repository.CourseUnitRepository;
import com.server.TIMS.examinations.api.ExaminationDtos;
import com.server.TIMS.examinations.application.ExaminationService;
import com.server.TIMS.registration.application.RegistrationService;
import com.server.TIMS.security.TenantContext;
import com.server.TIMS.student.api.StudentAcademicDtos;
import com.server.TIMS.student.domain.Student;
import com.server.TIMS.teaching.domain.CourseOffering;
import com.server.TIMS.teaching.repository.CourseOfferingRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class StudentAcademicSelfServiceTest {
    @AfterEach
    void clearTenant() {
        TenantContext.clear();
    }

    @Test
    void transcriptIncludesCourseAndAcademicPeriodLabels() {
        UUID institutionId = UUID.randomUUID();
        UUID studentId = UUID.randomUUID();
        UUID resultId = UUID.randomUUID();
        UUID offeringId = UUID.randomUUID();
        UUID courseId = UUID.randomUUID();
        UUID periodId = UUID.randomUUID();
        TenantContext.setInstitutionId(institutionId);

        CurrentStudentProvider currentStudent = mock(CurrentStudentProvider.class);
        Student student = mock(Student.class);
        when(student.getId()).thenReturn(studentId);
        when(currentStudent.currentStudent()).thenReturn(student);

        ExaminationService examinations = mock(ExaminationService.class);
        ExaminationDtos.ResultResponse result = new ExaminationDtos.ResultResponse(resultId, offeringId, studentId,
            UUID.randomUUID(), new BigDecimal("84.500"), "A", new BigDecimal("5.0"), true,
            com.server.TIMS.examinations.domain.ResultStatus.PUBLISHED);
        when(examinations.transcript(studentId)).thenReturn(new ExaminationDtos.TranscriptResponse(
            studentId, new BigDecimal("5.0"), new BigDecimal("5.0"), "ELIGIBLE_FOR_PROGRESSION", List.of(result)));

        CourseOfferingRepository offerings = mock(CourseOfferingRepository.class);
        CourseOffering offering = mock(CourseOffering.class);
        when(offerings.findByIdAndInstitutionId(offeringId, institutionId)).thenReturn(Optional.of(offering));
        when(offering.getCourseUnitId()).thenReturn(courseId);
        when(offering.getAcademicPeriodId()).thenReturn(periodId);
        CourseUnitRepository courses = mock(CourseUnitRepository.class);
        CourseUnit course = mock(CourseUnit.class);
        when(courses.findByIdAndInstitutionId(courseId, institutionId)).thenReturn(Optional.of(course));
        when(course.getCode()).thenReturn("CSC204");
        when(course.getTitle()).thenReturn("Data Structures");
        AcademicPeriodRepository periods = mock(AcademicPeriodRepository.class);
        AcademicPeriod period = mock(AcademicPeriod.class);
        when(periods.findByIdAndInstitutionId(periodId, institutionId)).thenReturn(Optional.of(period));
        when(period.getAcademicYear()).thenReturn("2026/27");
        when(period.getSemester()).thenReturn(Semester.SEMESTER_ONE);

        StudentAcademicSelfService service = new StudentAcademicSelfService(currentStudent,
            mock(RegistrationService.class), examinations, offerings, courses, periods);

        StudentAcademicDtos.TranscriptResponse transcript = service.myTranscript();

        assertThat(transcript.publishedResults()).containsExactly(new StudentAcademicDtos.PublishedResult(
            resultId, "CSC204", "Data Structures", "2026/27", "SEMESTER_ONE", new BigDecimal("84.500"),
            "A", new BigDecimal("5.0"), true));
    }
}
