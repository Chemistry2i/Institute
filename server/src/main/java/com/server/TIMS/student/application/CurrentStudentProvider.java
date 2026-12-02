package com.server.TIMS.student.application;

import com.server.TIMS.security.TenantContext;
import com.server.TIMS.security.TenantUserDetails;
import com.server.TIMS.student.domain.Student;
import com.server.TIMS.student.repository.StudentRepository;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

import java.util.UUID;

@Component
public class CurrentStudentProvider {
    private final StudentRepository students;

    public CurrentStudentProvider(StudentRepository students) {
        this.students = students;
    }

    public Student currentStudent() {
        UUID institutionId = TenantContext.requireInstitutionId();
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !(authentication.getPrincipal() instanceof TenantUserDetails account)
            || !institutionId.equals(account.getInstitutionId())) {
            throw new AccessDeniedException("An authenticated student account is required");
        }
        return students.findByInstitutionIdAndAccountId(institutionId, account.getUserId())
            .orElseThrow(() -> new AccessDeniedException("Authenticated account is not linked to a student record"));
    }
}
