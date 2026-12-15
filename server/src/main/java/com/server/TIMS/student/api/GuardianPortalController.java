package com.server.TIMS.student.api;

import com.server.TIMS.security.TenantContext;
import com.server.TIMS.student.domain.Student;
import com.server.TIMS.student.repository.StudentRepository;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;
import java.util.UUID;

@RestController
@RequestMapping("/students/guardian")
public class GuardianPortalController {
    private final StudentRepository students;
    private final JdbcTemplate jdbc;

    public GuardianPortalController(StudentRepository students, JdbcTemplate jdbc) {
        this.students = students;
        this.jdbc = jdbc;
    }

    public record GuardianStudentSummary(
        UUID studentId, String studentNumber, String studentName, String status,
        int admissionYear, String emergencyContactName, String emergencyContactRelationship,
        BigDecimal totalInvoiced, BigDecimal totalPaid, BigDecimal outstandingBalance
    ) {}

    @GetMapping("/summary")
    @PreAuthorize("hasAnyAuthority('students:read','student:self:read')")
    public GuardianStudentSummary summary(@RequestParam String studentNumber, @RequestParam String contactPhone) {
        UUID inst = TenantContext.requireInstitutionId();
        Student student = students.findByStudentNumberAndInstitutionId(studentNumber.trim(), inst)
            .orElseThrow(() -> new IllegalArgumentException("Student record not found"));
        String expectedPhone = student.getEmergencyContactPhone() == null ? "" : student.getEmergencyContactPhone().replaceAll("\\D", "");
        String providedPhone = contactPhone.replaceAll("\\D", "");
        if (expectedPhone.isEmpty() || !expectedPhone.equals(providedPhone)) {
            throw new IllegalArgumentException("Guardian contact phone does not match the student's emergency contact");
        }
        BigDecimal invoiced = jdbc.queryForObject(
            "SELECT COALESCE(SUM(total_amount), 0) FROM invoices WHERE institution_id = ? AND student_id = ? AND status = 'POSTED'",
            BigDecimal.class, inst.toString(), student.getId().toString());
        BigDecimal paid = jdbc.queryForObject(
            "SELECT COALESCE(SUM(amount), 0) FROM payment_receipts WHERE institution_id = ? AND student_id = ? AND reversed = 0",
            BigDecimal.class, inst.toString(), student.getId().toString());
        BigDecimal inv = invoiced == null ? BigDecimal.ZERO : invoiced;
        BigDecimal pd = paid == null ? BigDecimal.ZERO : paid;
        return new GuardianStudentSummary(
            student.getId(), student.getStudentNumber(),
            student.getFirstName() + " " + student.getLastName(),
            student.getStatus().name(), student.getAdmissionYear(),
            student.getEmergencyContactName(), student.getEmergencyContactRelationship(),
            inv, pd, inv.subtract(pd));
    }
}
