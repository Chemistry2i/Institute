package com.server.TIMS.learning.application;

import com.server.TIMS.audit.application.AuditService;
import com.server.TIMS.identity.domain.UserAccount;
import com.server.TIMS.identity.repository.UserAccountRepository;
import com.server.TIMS.learning.domain.VideoConferenceSession;
import com.server.TIMS.learning.repository.VideoConferenceSessionRepository;
import com.server.TIMS.security.TenantContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;
import java.util.UUID;

@Service
public class VideoConferenceService {
    private static final Set<String> PROVIDERS = Set.of("ZOOM", "TEAMS", "BBB", "MANUAL");
    private final VideoConferenceSessionRepository sessions;
    private final UserAccountRepository users;
    private final AuditService audit;

    public VideoConferenceService(VideoConferenceSessionRepository sessions, UserAccountRepository users, AuditService audit) {
        this.sessions = sessions;
        this.users = users;
        this.audit = audit;
    }

    public record CreateSessionRequest(UUID offeringId, String provider, String title, String joinUrl, String hostUrl,
                                       String passcode, LocalDateTime scheduledStart, Integer durationMinutes) {}
    public record RecordingRequest(String recordingUrl) {}
    public record SessionResponse(UUID id, UUID offeringId, String provider, String title, String meetingId,
                                  String hostUrl, String joinUrl, String passcode, LocalDateTime scheduledStart,
                                  int durationMinutes, String recordingUrl, String status, java.time.Instant createdAt) {}

    @Transactional
    public SessionResponse create(CreateSessionRequest request) {
        UUID institutionId = TenantContext.requireInstitutionId();
        String provider = request.provider() == null || request.provider().isBlank() ? "MANUAL" : request.provider().trim().toUpperCase();
        if (!PROVIDERS.contains(provider)) throw new IllegalArgumentException("Unsupported video provider: " + provider);
        if (request.offeringId() == null) throw new IllegalArgumentException("Course offering is required");
        if (request.scheduledStart() == null) throw new IllegalArgumentException("Scheduled start is required");

        String meetingId = "ZOOM".equals(provider) ? zoomMeetingId() : "meet-" + UUID.randomUUID().toString().substring(0, 8);
        String joinUrl = request.joinUrl() == null || request.joinUrl().isBlank() ? buildJoinUrl(provider, meetingId, request.hostUrl(), request.passcode()) : request.joinUrl().trim();
        if (!joinUrl.startsWith("https://")) throw new IllegalArgumentException("Join URL must be an HTTPS link");

        VideoConferenceSession session = new VideoConferenceSession(
            request.offeringId(), provider, request.title().trim(), meetingId,
            blankToNull(request.hostUrl()), joinUrl, blankToNull(request.passcode()),
            request.scheduledStart(), request.durationMinutes() == null || request.durationMinutes() <= 0 ? 60 : request.durationMinutes(),
            actorId());
        session.assignInstitutionId(institutionId);
        sessions.save(session);
        audit.record(actorId(), "CREATE", "VIDEO_CONFERENCE_SESSION", session.getId().toString(),
            "Video session '" + session.getTitle() + "' (" + provider + ") scheduled for offering " + request.offeringId());
        return respond(session);
    }

    @Transactional(readOnly = true)
    public List<SessionResponse> listByOffering(UUID offeringId) {
        UUID institutionId = TenantContext.requireInstitutionId();
        return sessions.findByInstitutionIdAndOfferingIdOrderByScheduledStartDesc(institutionId, offeringId)
            .stream().map(this::respond).toList();
    }

    @Transactional(readOnly = true)
    public List<SessionResponse> listAll() {
        UUID institutionId = TenantContext.requireInstitutionId();
        return sessions.findByInstitutionIdOrderByScheduledStartDesc(institutionId)
            .stream().map(this::respond).toList();
    }

    @Transactional(readOnly = true)
    public List<SessionResponse> upcoming() {
        UUID institutionId = TenantContext.requireInstitutionId();
        LocalDateTime from = LocalDateTime.now().minusHours(2);
        return sessions.findByInstitutionIdAndStatusOrderByScheduledStartAsc(institutionId, "SCHEDULED")
            .stream().filter(s -> !s.getScheduledStart().isBefore(from)).map(this::respond).toList();
    }

    @Transactional
    public SessionResponse cancel(UUID id) {
        VideoConferenceSession session = owned(id);
        session.cancel();
        sessions.save(session);
        audit.record(actorId(), "CANCEL", "VIDEO_CONFERENCE_SESSION", id.toString(), "Video session cancelled");
        return respond(session);
    }

    @Transactional
    public SessionResponse attachRecording(UUID id, RecordingRequest request) {
        if (request.recordingUrl() == null || request.recordingUrl().isBlank())
            throw new IllegalArgumentException("Recording URL is required");
        if (!request.recordingUrl().trim().startsWith("https://"))
            throw new IllegalArgumentException("Recording URL must be an HTTPS link");
        VideoConferenceSession session = owned(id);
        session.attachRecording(request.recordingUrl().trim());
        sessions.save(session);
        audit.record(actorId(), "UPDATE", "VIDEO_CONFERENCE_SESSION", id.toString(), "Recording attached to video session");
        return respond(session);
    }

    private VideoConferenceSession owned(UUID id) {
        return sessions.findByIdAndInstitutionId(id, TenantContext.requireInstitutionId())
            .orElseThrow(() -> new IllegalArgumentException("Video session not found"));
    }

    private String buildJoinUrl(String provider, String meetingId, String hostUrl, String passcode) {
        return switch (provider) {
            case "ZOOM" -> "https://zoom.us/j/" + meetingId + (blankToNull(passcode) == null ? "" : "?pwd=" + passcode.trim());
            case "TEAMS" -> "https://teams.microsoft.com/l/meetup-join/" + meetingId;
            case "BBB" -> {
                if (blankToNull(hostUrl) == null) throw new IllegalArgumentException("BigBlueButton host URL is required (or supply a join URL)");
                yield hostUrl.trim().replaceAll("/+$", "") + "/bigbluebutton/api/join?meetingID=" + meetingId;
            }
            default -> throw new IllegalArgumentException("A join URL is required for MANUAL sessions");
        };
    }

    private String zoomMeetingId() {
        String digits = UUID.randomUUID().toString().replaceAll("[^0-9]", "");
        while (digits.length() < 11) digits += UUID.randomUUID().toString().replaceAll("[^0-9]", "");
        return digits.substring(0, 11);
    }

    private String blankToNull(String value) { return value == null || value.isBlank() ? null : value.trim(); }

    private SessionResponse respond(VideoConferenceSession s) {
        return new SessionResponse(s.getId(), s.getOfferingId(), s.getProvider(), s.getTitle(), s.getMeetingId(),
            s.getHostUrl(), s.getJoinUrl(), s.getPasscode(), s.getScheduledStart(), s.getDurationMinutes(),
            s.getRecordingUrl(), s.getStatus(), s.getCreatedAt());
    }

    private UUID actorId() {
        var auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated()) return null;
        return users.findByEmailIgnoreCaseAndInstitutionId(auth.getName(), TenantContext.requireInstitutionId())
            .map(UserAccount::getId).orElse(null);
    }
}
