package com.server.TIMS.library.api;

import com.server.TIMS.library.application.LibraryExtensionsService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Pattern;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/library")
public class LibraryExtensionsController {
    private final LibraryExtensionsService service;

    public LibraryExtensionsController(LibraryExtensionsService service) {
        this.service = service;
    }

    @GetMapping(value = "/copies/{copyId}/barcode-label", produces = "image/svg+xml")
    @PreAuthorize("hasAnyAuthority('library:read','library:write')")
    public String barcodeLabel(@PathVariable java.util.UUID copyId) {
        return service.barcodeLabel(copyId);
    }

    @GetMapping("/isbn/{isbn}")
    @PreAuthorize("hasAnyAuthority('library:read','library:write')")
    public LibraryExtensionsDtos.IsbnMetadataResponse lookupIsbn(
        @PathVariable @Pattern(regexp = "[0-9Xx -]{10,17}") String isbn) {
        return service.lookupIsbn(isbn);
    }

    @PostMapping("/repository")
    @PreAuthorize("hasAuthority('library:write')")
    public LibraryExtensionsDtos.RepositoryItemResponse createRepositoryItem(
        @Valid @RequestBody LibraryExtensionsDtos.RepositoryItemRequest request) {
        return service.createRepositoryItem(request);
    }

    @PatchMapping("/repository/{itemId}/publication")
    @PreAuthorize("hasAuthority('library:write')")
    public void publishRepositoryItem(@PathVariable java.util.UUID itemId,
        @Valid @RequestBody LibraryExtensionsDtos.RepositoryPublishRequest request) {
        service.setRepositoryPublished(itemId, request.published());
    }

    @GetMapping("/repository")
    @PreAuthorize("hasAnyAuthority('library:read','library:write')")
    public List<LibraryExtensionsDtos.RepositoryItemResponse> repositoryItems() {
        return service.repositoryItems();
    }
}
