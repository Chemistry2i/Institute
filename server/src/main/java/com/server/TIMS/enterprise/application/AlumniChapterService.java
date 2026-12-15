package com.server.TIMS.enterprise.application;

import com.server.TIMS.audit.application.AuditService;
import com.server.TIMS.enterprise.domain.AlumniChapter;
import com.server.TIMS.enterprise.domain.AlumniChapterMembership;
import com.server.TIMS.enterprise.repository.AlumniChapterMembershipRepository;
import com.server.TIMS.enterprise.repository.AlumniChapterRepository;
import com.server.TIMS.enterprise.repository.AlumniProfileRepository;
import com.server.TIMS.security.TenantContext;
import com.server.TIMS.security.TenantUserDetails;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * Alumni chapter/association management: chapters, memberships and member counts.
 */
@Service
public class AlumniChapterService {

    private final AlumniChapterRepository chapters;
    private final AlumniChapterMembershipRepository memberships;
    private final AlumniProfileRepository alumniProfiles;
    private final AuditService audit;

    public AlumniChapterService(AlumniChapterRepository chapters,
                                AlumniChapterMembershipRepository memberships,
                                AlumniProfileRepository alumniProfiles,
                                AuditService audit) {
        this.chapters = chapters;
        this.memberships = memberships;
        this.alumniProfiles = alumniProfiles;
        this.audit = audit;
    }

    public record ChapterCreateRequest(String name, String region, String description) {}
    public record MembershipCreateRequest(UUID alumniProfileId) {}
    public record ChapterResponse(UUID id, String name, String region, String description, boolean active,
                                  long memberCount, Instant createdAt) {}
    public record MembershipResponse(UUID id, UUID chapterId, UUID alumniProfileId, Instant joinedAt) {}

    @Transactional(readOnly = true)
    public List<ChapterResponse> listChapters() {
        UUID tenant = TenantContext.requireInstitutionId();
        return chapters.findAllByInstitutionIdOrderByNameAsc(tenant).stream()
            .map(chapter -> toChapterResponse(chapter,
                memberships.countByInstitutionIdAndChapterId(tenant, chapter.getId())))
            .toList();
    }

    @Transactional
    public ChapterResponse createChapter(ChapterCreateRequest request) {
        UUID tenant = TenantContext.requireInstitutionId();
        String name = required(request.name(), "Chapter name");
        if (chapters.existsByInstitutionIdAndNameIgnoreCase(tenant, name)) {
            throw new IllegalArgumentException("An alumni chapter with this name already exists");
        }
        AlumniChapter chapter = new AlumniChapter(name, blank(request.region()), blank(request.description()), actorIdOrNull());
        chapter.assignInstitutionId(tenant);
        chapter = chapters.save(chapter);
        audit.record(actorIdOrNull(), "CREATE", "ALUMNI_CHAPTER", chapter.getId().toString(),
            "Alumni chapter created: " + name);
        return toChapterResponse(chapter, 0);
    }

    @Transactional
    public void setChapterActive(UUID chapterId, boolean active) {
        UUID tenant = TenantContext.requireInstitutionId();
        AlumniChapter chapter = requireChapter(chapterId, tenant);
        chapter.setActive(active);
        audit.record(actorIdOrNull(), active ? "ACTIVATE" : "DEACTIVATE", "ALUMNI_CHAPTER", chapterId.toString(),
            "Chapter " + chapter.getName() + (active ? " activated" : " deactivated"));
    }

    @Transactional(readOnly = true)
    public List<MembershipResponse> listMembers(UUID chapterId) {
        UUID tenant = TenantContext.requireInstitutionId();
        requireChapter(chapterId, tenant);
        return memberships.findAllByInstitutionIdAndChapterIdOrderByJoinedAtDesc(tenant, chapterId)
            .stream().map(this::toMembershipResponse).toList();
    }

    @Transactional
    public MembershipResponse addMember(UUID chapterId, MembershipCreateRequest request) {
        UUID tenant = TenantContext.requireInstitutionId();
        AlumniChapter chapter = requireChapter(chapterId, tenant);
        if (!chapter.isActive()) throw new IllegalArgumentException("Chapter is not active");
        alumniProfiles.findByIdAndInstitutionId(request.alumniProfileId(), tenant)
            .orElseThrow(() -> new IllegalArgumentException("Alumni profile not found"));
        if (memberships.existsByChapterIdAndAlumniProfileId(chapterId, request.alumniProfileId())) {
            throw new IllegalArgumentException("Alumnus is already a member of this chapter");
        }
        AlumniChapterMembership membership = new AlumniChapterMembership(chapterId, request.alumniProfileId());
        membership.assignInstitutionId(tenant);
        membership = memberships.save(membership);
        audit.record(actorIdOrNull(), "ADD_MEMBER", "ALUMNI_CHAPTER", chapterId.toString(),
            "Alumnus " + request.alumniProfileId() + " joined chapter " + chapter.getName());
        return toMembershipResponse(membership);
    }

    private AlumniChapter requireChapter(UUID chapterId, UUID tenant) {
        return chapters.findByIdAndInstitutionId(chapterId, tenant)
            .orElseThrow(() -> new IllegalArgumentException("Alumni chapter not found"));
    }

    private ChapterResponse toChapterResponse(AlumniChapter row, long memberCount) {
        return new ChapterResponse(row.getId(), row.getName(), row.getRegion(), row.getDescription(),
            row.isActive(), memberCount, row.getCreatedAt());
    }

    private MembershipResponse toMembershipResponse(AlumniChapterMembership row) {
        return new MembershipResponse(row.getId(), row.getChapterId(), row.getAlumniProfileId(), row.getJoinedAt());
    }

    private static String required(String value, String label) {
        if (value == null || value.isBlank()) throw new IllegalArgumentException(label + " is required");
        return value.trim();
    }

    private static String blank(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }

    private UUID actorIdOrNull() {
        var authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication != null && authentication.getPrincipal() instanceof TenantUserDetails user) {
            return user.getUserId();
        }
        return null;
    }
}
