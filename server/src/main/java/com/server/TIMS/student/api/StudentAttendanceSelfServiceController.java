package com.server.TIMS.student.api;

import com.server.TIMS.student.application.StudentAttendanceSelfService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/students/me/attendance-summary")
public class StudentAttendanceSelfServiceController {
    private final StudentAttendanceSelfService attendance;

    public StudentAttendanceSelfServiceController(StudentAttendanceSelfService attendance) {
        this.attendance = attendance;
    }

    @GetMapping
    @PreAuthorize("hasAuthority('student:self:read')")
    public StudentAttendanceDtos.Summary summary() {
        return attendance.summary();
    }
}
