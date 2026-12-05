package com.server.TIMS.student.application;

import com.server.TIMS.academic.domain.AcademicPeriod;
import com.server.TIMS.academic.domain.CourseUnit;
import com.server.TIMS.academic.repository.AcademicPeriodRepository;
import com.server.TIMS.academic.repository.CourseUnitRepository;
import com.server.TIMS.examinations.api.ExaminationDtos;
import com.server.TIMS.examinations.application.ExaminationService;
import com.server.TIMS.registration.api.RegistrationDtos;
import com.server.TIMS.registration.application.RegistrationService;
import com.server.TIMS.security.TenantContext;
import com.server.TIMS.student.api.StudentAcademicDtos;
import com.server.TIMS.teaching.domain.CourseOffering;
import com.server.TIMS.teaching.repository.CourseOfferingRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
public class StudentAcademicSelfService {
    private final CurrentStudentProvider currentStudent;
    private final RegistrationService registrations;
    private final ExaminationService examinations;
    private final CourseOfferingRepository offerings;
    private final CourseUnitRepository courses;
    private final AcademicPeriodRepository periods;

    public StudentAcademicSelfService(CurrentStudentProvider currentStudent,
                                      RegistrationService registrations,
                                      ExaminationService examinations,
                                      CourseOfferingRepository offerings,
                                      CourseUnitRepository courses,
                                      AcademicPeriodRepository periods) {
        this.currentStudent = currentStudent;
        this.registrations = registrations;
        this.examinations = examinations;
        this.offerings = offerings;
        this.courses = courses;
        this.periods = periods;
    }

    @Transactional(readOnly = true)
    public List<RegistrationDtos.Response> myRegistrations(UUID academicPeriodId) {
        return registrations.studentRegistrations(currentStudent.currentStudent().getId(), academicPeriodId);
    }

    @Transactional(readOnly = true)
    public List<RegistrationDtos.StudentHistoryResponse> myRegistrationHistory() {
        return registrationHistoryForStudent(currentStudent.currentStudent().getId());
    }

    @Transactional(readOnly = true)
    public List<RegistrationDtos.CourseRegistrationSlipResponse> myRegistrationSlips() {
        return registrations.latestSlips(currentStudent.currentStudent().getId());
    }

    List<RegistrationDtos.StudentHistoryResponse> registrationHistoryForStudent(UUID studentId) {
        return registrations.studentRegistrationHistory(studentId);
    }

    @Transactional(readOnly = true)
    public List<RegistrationDtos.StudentOfferingOption> availableRegistrationOptions() {
        return registrations.availableStudentOfferings(currentStudent.currentStudent().getId());
    }

    @Transactional
    public RegistrationDtos.Response addRegistration(UUID offeringId) {
        return registrations.registerForStudent(currentStudent.currentStudent().getId(), offeringId);
    }

    @Transactional
    public RegistrationDtos.Response requestRegistrationDrop(UUID registrationId) {
        return registrations.requestDropForStudent(registrationId, currentStudent.currentStudent().getId());
    }

    @Transactional(readOnly = true)
    public StudentAcademicDtos.TranscriptResponse myTranscript() {
        return transcriptForStudent(currentStudent.currentStudent().getId());
    }

    StudentAcademicDtos.TranscriptResponse transcriptForStudent(UUID studentId) {
        UUID institutionId = TenantContext.requireInstitutionId();
        ExaminationDtos.TranscriptResponse transcript = examinations.transcript(studentId);
        List<StudentAcademicDtos.PublishedResult> results = transcript.publishedResults().stream()
            .map(result -> {
                CourseOffering offering = offerings.findByIdAndInstitutionId(result.offeringId(), institutionId)
                    .orElseThrow(() -> new IllegalStateException("Published result offering is unavailable"));
                CourseUnit course = courses.findByIdAndInstitutionId(offering.getCourseUnitId(), institutionId)
                    .orElseThrow(() -> new IllegalStateException("Published result course unit is unavailable"));
                AcademicPeriod period = periods.findByIdAndInstitutionId(offering.getAcademicPeriodId(), institutionId)
                    .orElseThrow(() -> new IllegalStateException("Published result academic period is unavailable"));
                return new StudentAcademicDtos.PublishedResult(result.id(), course.getCode(), course.getTitle(),
                    period.getAcademicYear(), period.getSemester().name(),
                    result.courseworkMark(), result.examMark(), result.totalScore(), result.grade(),
                    result.gradePoints(), result.passStatus());
            }).toList();
        return new StudentAcademicDtos.TranscriptResponse(transcript.studentId(), transcript.gpa(),
            transcript.cgpa(), transcript.progression(), results);
    }
}
