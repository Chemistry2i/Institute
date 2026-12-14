package com.server.TIMS.internship.domain;

import com.server.TIMS.common.domain.InstitutionScopedEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "research_team_members")
public class ResearchTeamMember extends InstitutionScopedEntity {
    @Column(name = "proposal_id", length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID proposalId;

    @Column(name = "project_id", length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID projectId;

    @Column(name = "member_id", nullable = false, length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID memberId;

    @Enumerated(EnumType.STRING)
    @Column(name = "role", nullable = false, length = 80)
    private TeamMemberRole role;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();

    protected ResearchTeamMember() {}

    public ResearchTeamMember(UUID proposalId, UUID projectId, UUID memberId, TeamMemberRole role) {
        this.proposalId = proposalId;
        this.projectId = projectId;
        this.memberId = memberId;
        this.role = role;
    }

    public UUID getProposalId() { return proposalId; }
    public UUID getProjectId() { return projectId; }
    public UUID getMemberId() { return memberId; }
    public TeamMemberRole getRole() { return role; }
    public Instant getCreatedAt() { return createdAt; }
}
