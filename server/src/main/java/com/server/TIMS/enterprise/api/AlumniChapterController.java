package com.server.TIMS.enterprise.api;

import com.server.TIMS.enterprise.application.AlumniChapterService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/enterprise/alumni/chapters")
public class AlumniChapterController {

    private final AlumniChapterService service;

    public AlumniChapterController(AlumniChapterService service) {
        this.service = service;
    }

    @GetMapping
    @PreAuthorize("hasAnyAuthority('graduation:alumni:manage', 'graduation:read', 'reports:read')")
    public List<AlumniChapterService.ChapterResponse> chapters() {
        return service.listChapters();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAuthority('graduation:alumni:manage')")
    public AlumniChapterService.ChapterResponse createChapter(@Valid @RequestBody ChapterCreateRequest request) {
        return service.createChapter(new AlumniChapterService.ChapterCreateRequest(
            request.name(), request.region(), request.description()));
    }

    @PostMapping("/{id}/activate")
    @PreAuthorize("hasAuthority('graduation:alumni:manage')")
    public void activateChapter(@PathVariable UUID id, @RequestParam boolean active) {
        service.setChapterActive(id, active);
    }

    @GetMapping("/{id}/members")
    @PreAuthorize("hasAnyAuthority('graduation:alumni:manage', 'graduation:read', 'reports:read')")
    public List<AlumniChapterService.MembershipResponse> members(@PathVariable UUID id) {
        return service.listMembers(id);
    }

    @PostMapping("/{id}/members")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAuthority('graduation:alumni:manage')")
    public AlumniChapterService.MembershipResponse addMember(@PathVariable UUID id,
                                                              @Valid @RequestBody MembershipCreateRequest request) {
        return service.addMember(id, new AlumniChapterService.MembershipCreateRequest(request.alumniProfileId()));
    }

    public record ChapterCreateRequest(@NotBlank @Size(max = 200) String name,
                                       @Size(max = 120) String region,
                                       @Size(max = 2000) String description) {}
    public record MembershipCreateRequest(@NotNull UUID alumniProfileId) {}
}
