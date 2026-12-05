package com.server.TIMS.documents.api;

import com.server.TIMS.documents.repository.CourseRegistrationSlipRepository;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/documents/verify/registration-slip")
public class RegistrationSlipVerificationController {
    private final CourseRegistrationSlipRepository slips;

    public RegistrationSlipVerificationController(CourseRegistrationSlipRepository slips) {
        this.slips = slips;
    }

    @GetMapping("/{institutionId}/{verificationCode}")
    public Map<String, Object> verify(@PathVariable UUID institutionId,
                                      @PathVariable String verificationCode) {
        var slip = slips.findByInstitutionIdAndVerificationCode(institutionId, verificationCode)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                "Registration slip not found"));
        boolean valid = "ISSUED".equals(slip.getStatus()) || "REISSUED".equals(slip.getStatus());
        return Map.of(
            "documentNumber", slip.getDocumentNumber(),
            "documentStatus", slip.getStatus(),
            "verificationStatus", valid ? "VALID" : "INVALID",
            "courseCode", slip.getCourseCode(),
            "courseName", slip.getCourseName(),
            "academicPeriodId", slip.getAcademicPeriodId().toString(),
            "version", slip.getVersionNumber(),
            "issuedAt", slip.getIssuedAt().toString()
        );
    }
}
