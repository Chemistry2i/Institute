package com.server.TIMS.student.api;

import com.server.TIMS.examinations.api.ExaminationDtos;
import com.server.TIMS.registration.api.RegistrationDtos;
import com.server.TIMS.student.application.StudentAcademicSelfService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/students/me")
public class StudentSelfServiceController {
    private final StudentAcademicSelfService selfService;

    public StudentSelfServiceController(StudentAcademicSelfService selfService) {
        this.selfService = selfService;
    }

    @GetMapping("/registrations")
    @PreAuthorize("hasAuthority('student:self:read')")
    public List<RegistrationDtos.Response> registrations(@RequestParam UUID academicPeriodId) {
        return selfService.myRegistrations(academicPeriodId);
    }

    @GetMapping("/registration-history")
    @PreAuthorize("hasAuthority('student:self:read')")
    public List<RegistrationDtos.StudentHistoryResponse> registrationHistory() {
        return selfService.myRegistrationHistory();
    }

    @GetMapping("/transcript")
    @PreAuthorize("hasAuthority('student:self:read')")
    public ExaminationDtos.TranscriptResponse transcript() {
        return selfService.myTranscript();
    }
}
