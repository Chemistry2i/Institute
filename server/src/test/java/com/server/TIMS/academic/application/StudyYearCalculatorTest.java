package com.server.TIMS.academic.application;

import com.server.TIMS.academic.domain.AcademicPeriod;
import com.server.TIMS.academic.domain.Programme;
import com.server.TIMS.academic.domain.Semester;
import com.server.TIMS.student.domain.Student;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class StudyYearCalculatorTest {
    @Test
    void keepsBothSemestersInAnAcademicYearAtTheSameStudyYear() {
        Student student = student(2026);
        Programme programme = programme(3);

        int firstSemester = StudyYearCalculator.requireForPeriod(student,
            period("2026/2027", Semester.SEMESTER_ONE), programme);
        int secondSemester = StudyYearCalculator.requireForPeriod(student,
            period("2026/2027", Semester.SEMESTER_TWO), programme);

        assertThat(firstSemester).isEqualTo(1);
        assertThat(secondSemester).isEqualTo(1);
    }

    @Test
    void advancesEachAcademicYearButNeverBeyondProgrammeDuration() {
        Student student = student(2026);
        Programme programme = programme(3);

        assertThat(StudyYearCalculator.requireForPeriod(student,
            period("2027/2028", Semester.SEMESTER_ONE), programme)).isEqualTo(2);
        assertThat(StudyYearCalculator.requireForPeriod(student,
            period("2031/2032", Semester.SEMESTER_ONE), programme)).isEqualTo(3);
    }

    @Test
    void doesNotResolvePeriodsBeforeAdmissionYear() {
        assertThat(StudyYearCalculator.forPeriod(student(2026),
            period("2025/2026", Semester.SEMESTER_TWO), programme(3))).isEmpty();
    }

    private Student student(int admissionYear) {
        return new Student("STU-1", "Test", "Student", "student@example.org",
            UUID.randomUUID(), admissionYear);
    }

    private Programme programme(int durationYears) {
        return new Programme("TEST", "Test programme", "Test faculty", durationYears, 120);
    }

    private AcademicPeriod period(String academicYear, Semester semester) {
        return new AcademicPeriod(academicYear, semester,
            LocalDate.of(2026, 8, 1), LocalDate.of(2026, 12, 1), true);
    }
}
