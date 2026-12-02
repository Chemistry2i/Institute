package com.server.TIMS.student.application;

import com.server.TIMS.examinations.api.ExaminationDtos;
import com.server.TIMS.examinations.application.ExaminationService;
import com.server.TIMS.registration.api.RegistrationDtos;
import com.server.TIMS.registration.application.RegistrationService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
public class StudentAcademicSelfService {
    private final CurrentStudentProvider currentStudent;
    private final RegistrationService registrations;
    private final ExaminationService examinations;

    public StudentAcademicSelfService(CurrentStudentProvider currentStudent,
                                      RegistrationService registrations,
                                      ExaminationService examinations) {
        this.currentStudent = currentStudent;
        this.registrations = registrations;
        this.examinations = examinations;
    }

    @Transactional(readOnly = true)
    public List<RegistrationDtos.Response> myRegistrations(UUID academicPeriodId) {
        return registrations.studentRegistrations(currentStudent.currentStudent().getId(), academicPeriodId);
    }

    @Transactional(readOnly = true)
    public List<RegistrationDtos.StudentHistoryResponse> myRegistrationHistory() {
        return registrations.studentRegistrationHistory(currentStudent.currentStudent().getId());
    }

    @Transactional(readOnly = true)
    public ExaminationDtos.TranscriptResponse myTranscript() {
        return examinations.transcript(currentStudent.currentStudent().getId());
    }
}
