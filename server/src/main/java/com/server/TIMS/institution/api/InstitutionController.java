package com.server.TIMS.institution.api;

import com.server.TIMS.institution.application.InstitutionService;
import jakarta.validation.Valid;
import org.springframework.http.MediaType;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/institutions")
public class InstitutionController {
    private final InstitutionService institutionService;

    public InstitutionController(InstitutionService institutionService) {
        this.institutionService = institutionService;
    }

    @PostMapping
    @PreAuthorize("hasAuthority('institution:write')")
    public InstitutionDtos.Response create(@Valid @RequestBody InstitutionDtos.CreateRequest request) {
        return institutionService.create(request);
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAuthority('institution:read')")
    public InstitutionDtos.Response get(@PathVariable UUID id) {
        return institutionService.get(id);
    }

    @GetMapping("/current")
    @PreAuthorize("hasAuthority('institution:read')")
    public InstitutionDtos.Response current() {
        return institutionService.current();
    }

    @GetMapping("/current/appearance")
    @PreAuthorize("hasAuthority('institution:read')")
    public InstitutionDtos.AppearanceResponse currentAppearance() {
        return institutionService.currentAppearance();
    }

    @PutMapping("/current/appearance")
    @PreAuthorize("hasAuthority('institution:write')")
    public InstitutionDtos.AppearanceResponse updateCurrentAppearance(
            @Valid @RequestBody InstitutionDtos.AppearanceRequest request) {
        return institutionService.updateCurrentAppearance(request);
    }

    @PostMapping(value = "/current/logo", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("hasAuthority('institution:write')")
    public InstitutionDtos.LogoResponse uploadCurrentLogo(@RequestParam("file") MultipartFile file) {
        return institutionService.uploadCurrentLogo(file);
    }

    @DeleteMapping("/current/logo")
    @PreAuthorize("hasAuthority('institution:write')")
    public void removeCurrentLogo() {
        institutionService.removeCurrentLogo();
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAuthority('institution:write')")
    public InstitutionDtos.Response update(@PathVariable UUID id, @Valid @RequestBody InstitutionDtos.UpdateRequest request) {
        return institutionService.update(id, request);
    }

    @GetMapping("/campuses")
    @PreAuthorize("hasAuthority('institution:read')")
    public List<InstitutionDtos.CampusResponse> campuses() {
        return institutionService.campuses();
    }

    @PostMapping("/campuses")
    @PreAuthorize("hasAuthority('institution:write')")
    public InstitutionDtos.CampusResponse createCampus(@Valid @RequestBody InstitutionDtos.CampusRequest request) {
        return institutionService.createCampus(request);
    }

    @PutMapping("/campuses/{id}")
    @PreAuthorize("hasAuthority('institution:write')")
    public InstitutionDtos.CampusResponse updateCampus(@PathVariable UUID id,
                                                       @Valid @RequestBody InstitutionDtos.CampusRequest request) {
        return institutionService.updateCampus(id, request);
    }
}
