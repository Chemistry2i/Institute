package com.server.TIMS.learning.api;

import com.server.TIMS.security.TenantContext;
import com.server.TIMS.security.TenantUserDetails;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/learning/discussion-forums")
public class CourseForumController {
    private final JdbcTemplate jdbc;

    public CourseForumController(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public record ForumRequest(@NotNull UUID courseOfferingId, @NotBlank @Size(max = 180) String title,
                               @Size(max = 1000) String description) {}
    public record ForumResponse(UUID id, UUID courseOfferingId, String title, String description,
                                boolean locked, Instant createdAt) {}
    public record PostRequest(@NotBlank @Size(max = 4000) String body) {}
    public record PostResponse(UUID id, UUID forumId, UUID authorUserId, String authorName, String body, Instant createdAt) {}

    @GetMapping
    @PreAuthorize("isAuthenticated()")
    public List<ForumResponse> list(@RequestParam(required = false) UUID courseOfferingId) {
        UUID inst = TenantContext.requireInstitutionId();
        if (courseOfferingId != null) {
            return jdbc.query(
                "SELECT id, course_offering_id, title, description, locked, created_at FROM course_discussion_forums WHERE institution_id = ? AND course_offering_id = ? ORDER BY created_at DESC",
                (rs, i) -> new ForumResponse(UUID.fromString(rs.getString("id")), UUID.fromString(rs.getString("course_offering_id")),
                    rs.getString("title"), rs.getString("description"), rs.getBoolean("locked"), rs.getTimestamp("created_at").toInstant()),
                inst.toString(), courseOfferingId.toString());
        }
        return jdbc.query(
            "SELECT id, course_offering_id, title, description, locked, created_at FROM course_discussion_forums WHERE institution_id = ? ORDER BY created_at DESC",
            (rs, i) -> new ForumResponse(UUID.fromString(rs.getString("id")), UUID.fromString(rs.getString("course_offering_id")),
                rs.getString("title"), rs.getString("description"), rs.getBoolean("locked"), rs.getTimestamp("created_at").toInstant()),
            inst.toString());
    }

    @PostMapping
    @PreAuthorize("isAuthenticated()")
    @Transactional
    public ForumResponse create(@Valid @RequestBody ForumRequest request) {
        UUID inst = TenantContext.requireInstitutionId();
        UUID id = UUID.randomUUID();
        Instant now = Instant.now();
        UUID actor = currentUserId();
        jdbc.update(
            "INSERT INTO course_discussion_forums (id, institution_id, course_offering_id, title, description, created_by, locked, created_at, updated_at) VALUES (?, ?, ?, ?, ?, ?, 0, ?, ?)",
            id.toString(), inst.toString(), request.courseOfferingId().toString(), request.title().trim(),
            request.description() == null ? null : request.description().trim(),
            actor == null ? null : actor.toString(), java.sql.Timestamp.from(now), java.sql.Timestamp.from(now));
        return new ForumResponse(id, request.courseOfferingId(), request.title().trim(), request.description(), false, now);
    }

    @GetMapping("/{forumId}/posts")
    @PreAuthorize("isAuthenticated()")
    public List<PostResponse> posts(@PathVariable UUID forumId) {
        UUID inst = TenantContext.requireInstitutionId();
        return jdbc.query(
            "SELECT id, forum_id, author_user_id, author_name, body, created_at FROM course_discussion_posts WHERE institution_id = ? AND forum_id = ? ORDER BY created_at ASC",
            (rs, i) -> new PostResponse(UUID.fromString(rs.getString("id")), UUID.fromString(rs.getString("forum_id")),
                UUID.fromString(rs.getString("author_user_id")), rs.getString("author_name"),
                rs.getString("body"), rs.getTimestamp("created_at").toInstant()),
            inst.toString(), forumId.toString());
    }

    @PostMapping("/{forumId}/posts")
    @PreAuthorize("isAuthenticated()")
    @Transactional
    public PostResponse addPost(@PathVariable UUID forumId, @Valid @RequestBody PostRequest request) {
        UUID inst = TenantContext.requireInstitutionId();
        UUID id = UUID.randomUUID();
        Instant now = Instant.now();
        UUID actor = currentUserId();
        String authorName = SecurityContextHolder.getContext().getAuthentication() != null
            ? SecurityContextHolder.getContext().getAuthentication().getName() : "User";
        jdbc.update(
            "INSERT INTO course_discussion_posts (id, institution_id, forum_id, author_user_id, author_name, body, created_at, updated_at) VALUES (?, ?, ?, ?, ?, ?, ?, ?)",
            id.toString(), inst.toString(), forumId.toString(),
            actor == null ? UUID.randomUUID().toString() : actor.toString(),
            authorName, request.body().trim(), java.sql.Timestamp.from(now), java.sql.Timestamp.from(now));
        return new PostResponse(id, forumId, actor, authorName, request.body().trim(), now);
    }

    private UUID currentUserId() {
        var auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && auth.getPrincipal() instanceof TenantUserDetails details) {
            return details.getUserId();
        }
        return null;
    }
}
