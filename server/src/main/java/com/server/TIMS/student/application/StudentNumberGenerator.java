package com.server.TIMS.student.application;

import com.server.TIMS.academic.domain.Programme;
import com.server.TIMS.academic.repository.ProgrammeRepository;
import com.server.TIMS.student.domain.Student;
import com.server.TIMS.student.domain.StudentNumberSequence;
import com.server.TIMS.student.repository.StudentNumberSequenceRepository;
import com.server.TIMS.student.repository.StudentRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Locale;
import java.util.UUID;

@Service
public class StudentNumberGenerator {
    private static final int STUDENT_NUMBER_MAX_LENGTH = 30;

    private final ProgrammeRepository programmes;
    private final StudentNumberSequenceRepository sequences;
    private final StudentRepository students;

    public StudentNumberGenerator(ProgrammeRepository programmes,
                                  StudentNumberSequenceRepository sequences,
                                  StudentRepository students) {
        this.programmes = programmes;
        this.sequences = sequences;
        this.students = students;
    }

    @Transactional
    public String generate(UUID institutionId, UUID programmeId, int admissionYear) {
        Programme programme = programmes.findByIdAndInstitutionIdForUpdate(programmeId, institutionId)
            .orElseThrow(() -> new IllegalArgumentException("The student's entry programme is not available"));
        String programmeCode = programme.getCode().trim().toUpperCase(Locale.ROOT);
        if (programmeCode.isEmpty()) {
            throw new IllegalStateException("The student's entry programme has no code for student-number generation");
        }

        String cohortSuffix = String.format(Locale.ROOT, "%02d", Math.floorMod(admissionYear, 100));
        String numberPrefix = programmeCode + cohortSuffix;
        StudentNumberSequence sequence = sequences
            .findByInstitutionIdAndProgrammeIdAndAdmissionYear(institutionId, programmeId, admissionYear)
            .orElseGet(() -> new StudentNumberSequence(programmeId, admissionYear,
                highestExistingSequence(institutionId, programmeId, admissionYear, numberPrefix)));
        sequence.assignInstitutionId(institutionId);
        long nextSequence = sequence.issueNextSequence();
        String studentNumber = numberPrefix + String.format(Locale.ROOT, "%04d", nextSequence);
        if (studentNumber.length() > STUDENT_NUMBER_MAX_LENGTH) {
            throw new IllegalStateException("The generated student number exceeds the supported length");
        }
        sequences.save(sequence);
        return studentNumber;
    }

    private long highestExistingSequence(UUID institutionId, UUID programmeId, int admissionYear, String numberPrefix) {
        long highest = 0;
        for (Student student : students.findAllByInstitutionIdAndProgrammeIdAndAdmissionYear(
            institutionId, programmeId, admissionYear)) {
            String studentNumber = student.getStudentNumber();
            if (studentNumber.length() <= numberPrefix.length()
                || !studentNumber.regionMatches(true, 0, numberPrefix, 0, numberPrefix.length())) {
                continue;
            }
            String suffix = studentNumber.substring(numberPrefix.length());
            if (suffix.matches("\\d{4,}")) {
                highest = Math.max(highest, Long.parseLong(suffix));
            }
        }
        return highest;
    }
}
