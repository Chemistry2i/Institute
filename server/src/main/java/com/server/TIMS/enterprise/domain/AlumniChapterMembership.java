package com.server.TIMS.enterprise.domain;

import com.server.TIMS.common.domain.InstitutionScopedEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Instant;
import java.util.UUID;

/**
 * Membership of an alumnus (enterprise_alumni_profiles row) in a chapter.
 */
@Entity
@Table(name = "alumni_chapter_memberships")
public class AlumniChapterMembership extends InstitutionScopedEntity {

    @Column(name = "chapter_id", nullable = false, length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID chapterId;

    @Column(name = "alumni_profile_id", nullable = false, length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID alumniProfileId;

    @Column(name = "joined_at", nullable = false, updatable = false)
    private Instant joinedAt = Instant.now();

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt = Instant.now();

    protected AlumniChapterMembership() {}

    public AlumniChapterMembership(UUID chapterId, UUID alumniProfileId) {
        this.chapterId = chapterId;
        this.alumniProfileId = alumniProfileId;
    }

    public UUID getChapterId() { return chapterId; }
    public UUID getAlumniProfileId() { return alumniProfileId; }
    public Instant getJoinedAt() { return joinedAt; }
    public Instant getCreatedAt() { return createdAt; }
}
