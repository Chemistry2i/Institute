package com.server.TIMS.library.api;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;
import java.util.UUID;

public final class LibraryExtensionsDtos {
    private LibraryExtensionsDtos() {}

    public record IsbnMetadataResponse(String isbn, String title, String author, String publisher,
                                       String edition, Integer publicationYear, String source) {}
    public record RepositoryItemRequest(@NotBlank @Size(max = 240) String title,
                                        @NotBlank @Size(max = 180) String author,
                                        @Size(max = 4000) String abstractText,
                                        @NotBlank @Size(max = 1000)
                                        @Pattern(regexp = "https://.+") String documentUrl,
                                        LocalDate embargoUntil, boolean published) {}
    public record RepositoryUploadRequest(@NotBlank @Size(max = 240) String title,
                                          @NotBlank @Size(max = 180) String author,
                                          @Size(max = 4000) String abstractText,
                                          LocalDate embargoUntil, boolean published) {}
    public record RepositoryItemResponse(UUID id, String title, String author, String abstractText,
                                          String documentUrl, LocalDate embargoUntil,
                                          boolean published, boolean accessible) {}
    public record RepositoryPublishRequest(boolean published) {}
    public record DigitalLoanCreateRequest(@Size(max = 200) String borrowerLabel) {}
    public record DigitalLoanResponse(UUID id, UUID repositoryItemId, String title, UUID borrowerAccountId,
                                      String borrowerLabel, java.time.LocalDateTime borrowedAt,
                                      java.time.LocalDateTime dueAt, java.time.LocalDateTime returnedAt,
                                      String status) {}
}
