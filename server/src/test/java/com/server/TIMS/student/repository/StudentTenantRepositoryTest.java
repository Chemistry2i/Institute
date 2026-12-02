package com.server.TIMS.student.repository;

import com.server.TIMS.student.domain.Student;
import com.server.TIMS.student.domain.StudentStatus;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.data.domain.PageRequest;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
class StudentTenantRepositoryTest {
    @Autowired
    private StudentRepository students;

    @Test
    void searchAndIdLookupAreScopedToTheInstitution() {
        UUID firstInstitutionId = UUID.randomUUID();
        UUID secondInstitutionId = UUID.randomUUID();
        Student firstStudent = student("STU-001", "alex@example.org", firstInstitutionId);
        Student secondStudent = student("STU-002", "alex2@example.org", secondInstitutionId);
        students.saveAndFlush(firstStudent);
        students.saveAndFlush(secondStudent);

        assertThat(students.search(firstInstitutionId, "Alex", PageRequest.of(0, 10)).getContent())
            .extracting(Student::getId)
            .containsExactly(firstStudent.getId());
        assertThat(students.findByIdAndInstitutionId(secondStudent.getId(), firstInstitutionId))
            .isEmpty();
    }

    @Test
    void statusAndSearchFiltersAreScopedToTheInstitution() {
        UUID firstInstitutionId = UUID.randomUUID();
        UUID secondInstitutionId = UUID.randomUUID();
        Student heldStudent = student("STU-001", "held@example.org", firstInstitutionId);
        heldStudent.changeStatus(StudentStatus.ON_HOLD);
        Student otherTenantStudent = student("STU-002", "held2@example.org", secondInstitutionId);
        otherTenantStudent.changeStatus(StudentStatus.ON_HOLD);
        students.saveAndFlush(heldStudent);
        students.saveAndFlush(otherTenantStudent);

        assertThat(students.searchByStatus(firstInstitutionId, StudentStatus.ON_HOLD, "Alex", PageRequest.of(0, 10)).getContent())
            .containsExactly(heldStudent);
    }

    private Student student(String number, String email, UUID institutionId) {
        Student student = new Student(number, "Alex", number, email, UUID.randomUUID(), 2025);
        student.assignInstitutionId(institutionId);
        return student;
    }
}
