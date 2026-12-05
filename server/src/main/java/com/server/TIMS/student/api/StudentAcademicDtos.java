package com.server.TIMS.student.api;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

public final class StudentAcademicDtos {
    private StudentAcademicDtos() {}

    public record PublishedResult(UUID id, String courseCode, String courseTitle, String academicYear,
                                  String semester, BigDecimal courseworkMark, BigDecimal examMark,
                                  BigDecimal totalScore, String grade,
                                  BigDecimal gradePoints, boolean passStatus) {
        public PublishedResult(UUID id, String courseCode, String courseTitle, String academicYear,
                               String semester, BigDecimal totalScore, String grade,
                               BigDecimal gradePoints, boolean passStatus) {
            this(id, courseCode, courseTitle, academicYear, semester, null, null,
                totalScore, grade, gradePoints, passStatus);
        }
    }

    public record TranscriptResponse(UUID studentId, BigDecimal gpa, BigDecimal cgpa, String progression,
                                     List<PublishedResult> publishedResults) {}
}
