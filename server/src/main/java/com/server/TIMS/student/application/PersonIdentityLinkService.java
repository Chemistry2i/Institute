package com.server.TIMS.student.application;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
public class PersonIdentityLinkService {
    private final JdbcTemplate jdbc;

    public PersonIdentityLinkService(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Transactional
    public void link(UUID institutionId, UUID personId, UUID applicantId,
                     UUID studentId, UUID staffAccountId, UUID alumniId) {
        jdbc.update("""
            INSERT INTO person_identity_links
              (id, institution_id, person_id, applicant_id, student_id, staff_account_id, alumni_id, status)
            VALUES (?, ?, ?, ?, ?, ?, ?, 'ACTIVE')
            ON DUPLICATE KEY UPDATE
              applicant_id = COALESCE(VALUES(applicant_id), applicant_id),
              student_id = COALESCE(VALUES(student_id), student_id),
              staff_account_id = COALESCE(VALUES(staff_account_id), staff_account_id),
              alumni_id = COALESCE(VALUES(alumni_id), alumni_id),
              status = 'ACTIVE'
            """,
            UUID.randomUUID().toString(), institutionId.toString(), personId.toString(),
            applicantId == null ? null : applicantId.toString(),
            studentId == null ? null : studentId.toString(),
            staffAccountId == null ? null : staffAccountId.toString(),
            alumniId == null ? null : alumniId.toString());
    }
}
