package com.server.TIMS.academic.application;

import com.server.TIMS.academic.domain.AcademicPeriod;
import com.server.TIMS.academic.domain.Programme;
import com.server.TIMS.student.domain.Student;

import java.util.OptionalInt;

public final class StudyYearCalculator {
    private StudyYearCalculator() {}

    public static OptionalInt forPeriod(Student student, AcademicPeriod period, Programme programme) {
        if (student.getAdmissionYear() < 1) {
            throw new IllegalStateException("Student admission year must be configured");
        }
        if (programme.getDurationYears() < 1) {
            throw new IllegalStateException("Programme duration must be at least one year");
        }
        String academicYear = period.getAcademicYear();
        if (academicYear == null || !academicYear.matches("^\\d{4}.*")) {
            throw new IllegalStateException("Academic period year must start with a four-digit year");
        }
        int periodStartYear = Integer.parseInt(academicYear.substring(0, 4));
        int yearsSinceAdmission = periodStartYear - student.getAdmissionYear();
        if (yearsSinceAdmission < 0) return OptionalInt.empty();
        return OptionalInt.of(Math.min(yearsSinceAdmission + 1, programme.getDurationYears()));
    }

    public static int requireForPeriod(Student student, AcademicPeriod period, Programme programme) {
        return forPeriod(student, period, programme)
            .orElseThrow(() -> new IllegalArgumentException("Academic period predates the student's admission year"));
    }
}
