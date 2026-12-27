package com.server.TIMS.student.application;

import com.server.TIMS.academic.domain.Programme;
import com.server.TIMS.academic.repository.ProgrammeRepository;
import com.server.TIMS.student.domain.Student;
import com.server.TIMS.student.domain.StudentNumberSequence;
import com.server.TIMS.student.repository.StudentNumberSequenceRepository;
import com.server.TIMS.student.repository.StudentRepository;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class StudentNumberGeneratorTest {
    @Test
    void issuesNumbersFromFullProgrammeCodeAndEntryCohort() {
        UUID institutionId = UUID.randomUUID();
        UUID programmeId = UUID.randomUUID();
        UUID otherProgrammeId = UUID.randomUUID();
        Programme programme = mock(Programme.class);
        when(programme.getCode()).thenReturn("BLIS");
        Programme otherProgramme = mock(Programme.class);
        when(otherProgramme.getCode()).thenReturn("BSW");

        ProgrammeRepository programmes = mock(ProgrammeRepository.class);
        StudentNumberSequenceRepository sequences = mock(StudentNumberSequenceRepository.class);
        StudentRepository students = mock(StudentRepository.class);
        when(programmes.findByIdAndInstitutionIdForUpdate(programmeId, institutionId))
            .thenReturn(Optional.of(programme));
        when(programmes.findByIdAndInstitutionIdForUpdate(otherProgrammeId, institutionId))
            .thenReturn(Optional.of(otherProgramme));
        when(students.findAllByInstitutionIdAndProgrammeIdAndAdmissionYear(institutionId, programmeId, 2026))
            .thenReturn(List.of(new Student("BLIS260007", "Alex", "Student", "alex@example.test", programmeId, 2026)));
        when(students.findAllByInstitutionIdAndProgrammeIdAndAdmissionYear(institutionId, programmeId, 2027))
            .thenReturn(List.of());
        when(students.findAllByInstitutionIdAndProgrammeIdAndAdmissionYear(institutionId, otherProgrammeId, 2026))
            .thenReturn(List.of());

        Map<String, StudentNumberSequence> counters = new HashMap<>();
        when(sequences.findByInstitutionIdAndProgrammeIdAndAdmissionYear(institutionId, programmeId, 2026))
            .thenAnswer((invocation) -> Optional.ofNullable(counters.get(scopeKey(programmeId, 2026))));
        when(sequences.findByInstitutionIdAndProgrammeIdAndAdmissionYear(institutionId, programmeId, 2027))
            .thenAnswer((invocation) -> Optional.ofNullable(counters.get(scopeKey(programmeId, 2027))));
        when(sequences.findByInstitutionIdAndProgrammeIdAndAdmissionYear(institutionId, otherProgrammeId, 2026))
            .thenAnswer((invocation) -> Optional.ofNullable(counters.get(scopeKey(otherProgrammeId, 2026))));
        when(sequences.save(any(StudentNumberSequence.class))).thenAnswer((invocation) -> {
            StudentNumberSequence sequence = invocation.getArgument(0);
            counters.put(scopeKey(sequence.getProgrammeId(), sequence.getAdmissionYear()), sequence);
            return sequence;
        });

        StudentNumberGenerator generator = new StudentNumberGenerator(programmes, sequences, students);

        assertThat(generator.generate(institutionId, programmeId, 2026)).isEqualTo("BLIS260008");
        assertThat(generator.generate(institutionId, programmeId, 2026)).isEqualTo("BLIS260009");
        assertThat(generator.generate(institutionId, programmeId, 2027)).isEqualTo("BLIS270001");
        assertThat(generator.generate(institutionId, otherProgrammeId, 2026)).isEqualTo("BSW260001");
    }

    private String scopeKey(UUID programmeId, int admissionYear) {
        return programmeId + ":" + admissionYear;
    }
}
