package com.server.TIMS.library.application;

import com.fasterxml.jackson.databind.JsonNode;
import com.server.TIMS.audit.application.AuditService;
import com.server.TIMS.documents.application.DocumentStorageService;
import com.server.TIMS.library.api.LibraryExtensionsDtos;
import com.server.TIMS.library.domain.LibraryCopy;
import com.server.TIMS.library.repository.LibraryCopyRepository;
import com.server.TIMS.security.TenantContext;
import com.server.TIMS.security.TenantUserDetails;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatusCode;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDate;
import java.net.URI;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Locale;
import java.util.UUID;

@Service
public class LibraryExtensionsService {
    private static final Map<Character, String> CODE39 = Map.ofEntries(
        Map.entry('0', "nnnwwnwnn"), Map.entry('1', "wnnwnnnnw"), Map.entry('2', "nnwwnnnnw"),
        Map.entry('3', "wnwwnnnnn"), Map.entry('4', "nnnwwnnnw"), Map.entry('5', "wnnwwnnnn"),
        Map.entry('6', "nnwwwnnnn"), Map.entry('7', "nnnwnnwnw"), Map.entry('8', "wnnwnnwnn"),
        Map.entry('9', "nnwwnnwnn"), Map.entry('A', "wnnnnwnnw"), Map.entry('B', "nnwnnwnnw"),
        Map.entry('C', "wnwnnwnnn"), Map.entry('D', "nnnnwwnnw"), Map.entry('E', "wnnnwwnnn"),
        Map.entry('F', "nnwnwwnnn"), Map.entry('G', "nnnnnwwnw"), Map.entry('H', "wnnnnwwnn"),
        Map.entry('I', "nnwnnwwnn"), Map.entry('J', "nnnnwwwnn"), Map.entry('K', "wnnnnnnww"),
        Map.entry('L', "nnwnnnnww"), Map.entry('M', "wnwnnnnwn"), Map.entry('N', "nnnnwnnww"),
        Map.entry('O', "wnnnwnnwn"), Map.entry('P', "nnwnwnnwn"), Map.entry('Q', "nnnnnnwww"),
        Map.entry('R', "wnnnnnwwn"), Map.entry('S', "nnwnnnwwn"), Map.entry('T', "nnnnwnwwn"),
        Map.entry('U', "wwnnnnnnw"), Map.entry('V', "nwwnnnnnw"), Map.entry('W', "wwwnnnnnn"),
        Map.entry('X', "nwnnwnnnw"), Map.entry('Y', "wwnnwnnnn"), Map.entry('Z', "nwwnwnnnn"),
        Map.entry('-', "nwnnnnwnw"), Map.entry('.', "wwnnnnwnn"), Map.entry(' ', "nwwnnnwnn"),
        Map.entry('$', "nwnwnwnnn"), Map.entry('/', "nwnwnnnwn"), Map.entry('+', "nwnnnwnwn"),
        Map.entry('%', "nnnwnwnwn"), Map.entry('*', "nwnnwnwnn")
    );

    private final JdbcTemplate jdbc;
    private final RestClient restClient;
    private final LibraryCopyRepository copies;
    private final AuditService audit;
    private final DocumentStorageService documentStorage;

    @Value("${tims.library.isbn-lookup-enabled:false}")
    private boolean isbnLookupEnabled;

    @Value("${tims.library.isbn-provider:OPEN_LIBRARY}")
    private String isbnProvider;

    @Value("${tims.library.google-books-api-key:}")
    private String googleBooksApiKey;

    public LibraryExtensionsService(JdbcTemplate jdbc, LibraryCopyRepository copies,
                                    AuditService audit, DocumentStorageService documentStorage) {
        this.jdbc = jdbc;
        this.restClient = RestClient.create();
        this.copies = copies;
        this.audit = audit;
        this.documentStorage = documentStorage;
    }

    @Transactional(readOnly = true)
    public String barcodeLabel(UUID copyId) {
        UUID tenant = TenantContext.requireInstitutionId();
        LibraryCopy copy = copies.findByIdAndInstitutionId(copyId, tenant)
            .orElseThrow(() -> new IllegalArgumentException("Library copy not found"));
        String barcode = copy.getBarcode().toUpperCase(Locale.ROOT);
        if (barcode.isBlank() || barcode.length() > 50
            || barcode.chars().anyMatch(character -> !CODE39.containsKey((char) character))) {
            throw new IllegalArgumentException("Barcode contains characters unsupported by Code 39 label output");
        }
        String value = "*" + barcode + "*";
        int quiet = 12;
        int module = 2;
        int x = quiet;
        StringBuilder bars = new StringBuilder();
        for (int c = 0; c < value.length(); c++) {
            String pattern = CODE39.get(value.charAt(c));
            for (int i = 0; i < pattern.length(); i++) {
                int width = pattern.charAt(i) == 'w' ? module * 3 : module;
                if (i % 2 == 0) {
                    bars.append("<rect x=\"").append(x).append("\" y=\"8\" width=\"")
                        .append(width).append("\" height=\"64\"/>");
                }
                x += width;
            }
            if (c < value.length() - 1) x += module;
        }
        int totalWidth = x + quiet;
        String label = escapeXml(barcode);
        return "<svg xmlns=\"http://www.w3.org/2000/svg\" role=\"img\" aria-label=\"Barcode "
            + label + "\" viewBox=\"0 0 " + totalWidth + " 96\" width=\"" + totalWidth
            + "\" height=\"96\"><rect width=\"100%\" height=\"100%\" fill=\"white\"/>"
            + "<g fill=\"black\">" + bars + "</g><text x=\"50%\" y=\"90\" text-anchor=\"middle\""
            + " font-family=\"sans-serif\" font-size=\"14\">" + label + "</text></svg>";
    }

    @Transactional(readOnly = true)
    public LibraryExtensionsDtos.IsbnMetadataResponse lookupIsbn(String rawIsbn) {
        TenantContext.requireInstitutionId();
        String isbn = normalizeIsbn(rawIsbn);
        if (!isbnLookupEnabled) throw new IllegalStateException("ISBN metadata lookup is disabled by configuration");
        String provider = isbnProvider.trim().toUpperCase(Locale.ROOT);
        return switch (provider) {
            case "OPEN_LIBRARY" -> lookupOpenLibrary(isbn);
            case "GOOGLE_BOOKS" -> lookupGoogleBooks(isbn);
            case "OPEN_LIBRARY_THEN_GOOGLE_BOOKS" -> fallbackLookup(isbn, true);
            case "GOOGLE_BOOKS_THEN_OPEN_LIBRARY" -> fallbackLookup(isbn, false);
            default -> throw new IllegalStateException("Unsupported configured ISBN metadata provider");
        };
    }

    @Transactional
    public LibraryExtensionsDtos.RepositoryItemResponse createRepositoryItem(
        LibraryExtensionsDtos.RepositoryItemRequest request) {
        UUID tenant = TenantContext.requireInstitutionId();
        UUID actor = actorId();
        if (!request.documentUrl().startsWith("https://")) {
            throw new IllegalArgumentException("Repository document URL must use HTTPS");
        }
        if (request.embargoUntil() != null && request.published()
            && request.embargoUntil().isBefore(LocalDate.now())) {
            throw new IllegalArgumentException("An embargo date cannot be in the past");
        }
        UUID itemId = UUID.randomUUID();
        jdbc.update("""
            insert into library_repository_items
              (id, institution_id, title, author, abstract_text, document_url,
               embargo_until, published, submitted_by)
            values (?, ?, ?, ?, ?, ?, ?, ?, ?)
            """, itemId.toString(), tenant.toString(), request.title().trim(), request.author().trim(),
            clean(request.abstractText()), request.documentUrl().trim(), request.embargoUntil(),
            request.published(), actor.toString());
        audit.record(actor, "CREATE", "LIBRARY_REPOSITORY_ITEM", itemId.toString(),
            "Repository item created with its embargo policy");
        return new LibraryExtensionsDtos.RepositoryItemResponse(itemId, request.title().trim(),
            request.author().trim(), clean(request.abstractText()), null,
            request.embargoUntil(), request.published(), false);
    }

    @Transactional
    public LibraryExtensionsDtos.RepositoryItemResponse uploadRepositoryItem(
        LibraryExtensionsDtos.RepositoryUploadRequest request, MultipartFile upload) {
        UUID tenant = TenantContext.requireInstitutionId();
        UUID actor = actorId();
        if (request.embargoUntil() != null && request.published()
            && request.embargoUntil().isBefore(LocalDate.now())) {
            throw new IllegalArgumentException("An embargo date cannot be in the past");
        }
        if (upload == null || upload.getOriginalFilename() == null
            || !upload.getOriginalFilename().toLowerCase(Locale.ROOT).endsWith(".pdf")) {
            throw new IllegalArgumentException("Repository documents must be uploaded as PDF files");
        }
        DocumentStorageService.StoredDocument stored = documentStorage.store(upload);
        UUID itemId = UUID.randomUUID();
        try {
            jdbc.update("""
                insert into library_repository_items
                  (id, institution_id, title, author, abstract_text, document_url, embargo_until,
                   published, submitted_by, storage_key, stored_file_name, content_type, file_size,
                   cloudinary_public_id, cloudinary_resource_type, cloudinary_format, cloudinary_version)
                values (?, ?, ?, ?, ?, null, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                """, itemId.toString(), tenant.toString(), request.title().trim(), request.author().trim(),
                clean(request.abstractText()), request.embargoUntil(), request.published(), actor.toString(),
                stored.key(), stored.fileName(), stored.contentType(), stored.size(), stored.publicId(),
                stored.resourceType(), stored.format(), stored.version());
            audit.record(actor, "UPLOAD", "LIBRARY_REPOSITORY_ITEM", itemId.toString(),
                "Repository PDF stored with embargo controls");
        } catch (RuntimeException ex) {
            documentStorage.delete(stored.key(), stored.publicId(), stored.resourceType());
            throw ex;
        }
        LocalDate today = LocalDate.now();
        boolean accessible = request.published()
            && (request.embargoUntil() == null || !request.embargoUntil().isAfter(today));
        return new LibraryExtensionsDtos.RepositoryItemResponse(itemId, request.title().trim(),
            request.author().trim(), clean(request.abstractText()),
            accessible ? "/library/repository/" + itemId + "/file" : null,
            request.embargoUntil(), request.published(), accessible);
    }

    @Transactional(readOnly = true)
    public DocumentStorageService.StoredFile repositoryFile(UUID itemId) {
        UUID tenant = TenantContext.requireInstitutionId();
        List<Map<String, Object>> rows = jdbc.queryForList("""
            select published, embargo_until, storage_key, stored_file_name, content_type,
                   cloudinary_public_id, cloudinary_resource_type, cloudinary_format, cloudinary_version
            from library_repository_items where id = ? and institution_id = ?
            """, itemId.toString(), tenant.toString());
        if (rows.isEmpty()) throw new IllegalArgumentException("Repository item not found");
        Map<String, Object> row = rows.getFirst();
        boolean manager = hasAuthority("library:write");
        boolean published = Boolean.TRUE.equals(row.get("published"));
        LocalDate embargo = row.get("embargo_until") instanceof java.sql.Date date ? date.toLocalDate() : null;
        boolean accessible = published && (embargo == null || !embargo.isAfter(LocalDate.now()));
        if (!accessible && !manager) throw new org.springframework.security.access.AccessDeniedException(
            "Repository item is not available during its embargo");
        if (!manager) {
            String email = SecurityContextHolder.getContext().getAuthentication() == null
                ? "" : SecurityContextHolder.getContext().getAuthentication().getName();
            List<UUID> linkedPeople = jdbc.queryForList("""
                select distinct person_id from person_identity_links
                where institution_id = ?
                  and (student_id in (select id from students where institution_id = ? and lower(email) = lower(?))
                       or staff_account_id in (select id from user_accounts where institution_id = ? and lower(email) = lower(?)))
                """, UUID.class, tenant.toString(), tenant.toString(), email,
                tenant.toString(), email);
            boolean granted = linkedPeople.stream().anyMatch(personId ->
                jdbc.queryForObject("""
                    select count(*) from e_library_access_grants
                    where institution_id = ? and person_id = ? and revoked_at is null
                      and (expires_at is null or expires_at > CURRENT_TIMESTAMP)
                      and (repository_item_id is null or repository_item_id = ?)
                    """, Integer.class, tenant.toString(), personId.toString(), itemId.toString()) > 0);
            if (!granted) throw new org.springframework.security.access.AccessDeniedException(
                "A valid off-campus or institutional repository grant is required");
        }
        if (row.get("storage_key") == null) {
            throw new IllegalArgumentException("This legacy repository record has no managed binary");
        }
        byte[] content = documentStorage.retrieve(String.valueOf(row.get("storage_key")),
            row.get("cloudinary_public_id") == null ? null : String.valueOf(row.get("cloudinary_public_id")),
            row.get("cloudinary_resource_type") == null ? null : String.valueOf(row.get("cloudinary_resource_type")),
            row.get("cloudinary_format") == null ? null : String.valueOf(row.get("cloudinary_format")),
            row.get("cloudinary_version") instanceof Number number ? number.longValue() : null);
        return new DocumentStorageService.StoredFile(content,
            String.valueOf(row.get("stored_file_name")), String.valueOf(row.get("content_type")));
    }

    @Transactional
    public void setRepositoryPublished(UUID itemId, boolean published) {
        UUID tenant = TenantContext.requireInstitutionId();
        UUID actor = actorId();
        int updated = jdbc.update("""
            update library_repository_items set published = ?
            where id = ? and institution_id = ?
            """, published, itemId.toString(), tenant.toString());
        if (updated != 1) throw new IllegalArgumentException("Repository item not found");
        audit.record(actor, published ? "PUBLISH" : "UNPUBLISH", "LIBRARY_REPOSITORY_ITEM",
            itemId.toString(), "Repository publication state changed; embargo remains enforced");
    }

    @Transactional(readOnly = true)
    public List<LibraryExtensionsDtos.RepositoryItemResponse> repositoryItems() {
        UUID tenant = TenantContext.requireInstitutionId();
        boolean manager = hasAuthority("library:write");
        List<java.util.Map<String, Object>> rows = jdbc.queryForList("""
            select id, title, author, abstract_text, document_url, storage_key, embargo_until, published
            from library_repository_items where institution_id = ?
            order by created_at desc
            """, tenant.toString());
        LocalDate today = LocalDate.now();
        List<LibraryExtensionsDtos.RepositoryItemResponse> result = new ArrayList<>();
        for (var row : rows) {
            LocalDate embargo = row.get("embargo_until") instanceof java.sql.Date date
                ? date.toLocalDate() : null;
            boolean published = Boolean.TRUE.equals(row.get("published"));
            boolean publishedAndUnembargoed = published && (embargo == null || !embargo.isAfter(today));
            if (!manager && !publishedAndUnembargoed) continue;
            boolean accessible = publishedAndUnembargoed && row.get("storage_key") != null;
            result.add(new LibraryExtensionsDtos.RepositoryItemResponse(
                UUID.fromString(String.valueOf(row.get("id"))),
                String.valueOf(row.get("title")), String.valueOf(row.get("author")),
                String.valueOf(row.get("abstract_text")), accessible
                    ? "/library/repository/" + row.get("id") + "/file" : null,
                embargo, published, accessible));
        }
        return List.copyOf(result);
    }

    /**
     * Digital lending: borrow a published, unembargoed repository item (e-book) for 14 days.
     * One active loan per borrower per item; managers may borrow on behalf via borrowerLabel.
     */
    @Transactional
    public LibraryExtensionsDtos.DigitalLoanResponse checkoutDigitalLoan(UUID itemId,
            LibraryExtensionsDtos.DigitalLoanCreateRequest request) {
        UUID tenant = TenantContext.requireInstitutionId();
        UUID actor = actorId();
        List<java.util.Map<String, Object>> items = jdbc.queryForList("""
            select id, title, embargo_until, published from library_repository_items
            where institution_id = ? and id = ?
            """, tenant.toString(), itemId.toString());
        if (items.isEmpty()) throw new IllegalArgumentException("Repository item not found");
        var item = items.get(0);
        LocalDate embargo = item.get("embargo_until") instanceof java.sql.Date date ? date.toLocalDate() : null;
        boolean published = Boolean.TRUE.equals(item.get("published"));
        if (!published) throw new IllegalArgumentException("Repository item is not published for lending");
        if (embargo != null && embargo.isAfter(LocalDate.now())) {
            throw new IllegalArgumentException("Repository item is under embargo until " + embargo);
        }
        Integer activeLoans = jdbc.queryForObject("""
            select count(*) from library_digital_loans
            where institution_id = ? and repository_item_id = ? and borrower_account_id = ? and status = 'ACTIVE'
            """, Integer.class, tenant.toString(), itemId.toString(), actor.toString());
        if (activeLoans != null && activeLoans > 0) {
            throw new IllegalArgumentException("Borrower already has an active loan of this item");
        }
        UUID loanId = UUID.randomUUID();
        java.time.LocalDateTime now = java.time.LocalDateTime.now();
        java.time.LocalDateTime dueAt = now.plusDays(14);
        String borrowerLabel = request != null && request.borrowerLabel() != null && !request.borrowerLabel().isBlank()
            ? clean(request.borrowerLabel()) : null;
        jdbc.update("""
            insert into library_digital_loans
              (id, institution_id, repository_item_id, borrower_account_id, borrower_label,
               borrowed_at, due_at, status)
            values (?, ?, ?, ?, ?, ?, ?, 'ACTIVE')
            """, loanId.toString(), tenant.toString(), itemId.toString(), actor.toString(), borrowerLabel,
            java.sql.Timestamp.valueOf(now), java.sql.Timestamp.valueOf(dueAt));
        audit.record(actor, "DIGITAL_CHECKOUT", "LIBRARY_REPOSITORY_ITEM", itemId.toString(),
            "Digital loan created due " + dueAt.toLocalDate());
        return new LibraryExtensionsDtos.DigitalLoanResponse(loanId, itemId,
            String.valueOf(item.get("title")), actor, borrowerLabel, now, dueAt, null, "ACTIVE");
    }

    @Transactional
    public LibraryExtensionsDtos.DigitalLoanResponse returnDigitalLoan(UUID loanId) {
        UUID tenant = TenantContext.requireInstitutionId();
        UUID actor = actorId();
        int updated = jdbc.update("""
            update library_digital_loans set returned_at = CURRENT_TIMESTAMP, status = 'RETURNED'
            where institution_id = ? and id = ? and status = 'ACTIVE'
            """, tenant.toString(), loanId.toString());
        if (updated == 0) throw new IllegalArgumentException("Active digital loan not found");
        audit.record(actor, "DIGITAL_RETURN", "LIBRARY_DIGITAL_LOAN", loanId.toString(), "Digital loan returned");
        return listDigitalLoans().stream().filter(loan -> loan.id().equals(loanId)).findFirst()
            .orElseThrow(() -> new IllegalStateException("Returned digital loan could not be loaded"));
    }

    @Transactional(readOnly = true)
    public List<LibraryExtensionsDtos.DigitalLoanResponse> listDigitalLoans() {
        UUID tenant = TenantContext.requireInstitutionId();
        UUID actor = actorId();
        boolean manager = hasAuthority("library:write");
        List<java.util.Map<String, Object>> rows = manager
            ? jdbc.queryForList("""
                select l.id, l.repository_item_id, i.title, l.borrower_account_id, l.borrower_label,
                       l.borrowed_at, l.due_at, l.returned_at, l.status
                from library_digital_loans l
                join library_repository_items i on i.id = l.repository_item_id and i.institution_id = l.institution_id
                where l.institution_id = ?
                order by l.borrowed_at desc
                """, tenant.toString())
            : jdbc.queryForList("""
                select l.id, l.repository_item_id, i.title, l.borrower_account_id, l.borrower_label,
                       l.borrowed_at, l.due_at, l.returned_at, l.status
                from library_digital_loans l
                join library_repository_items i on i.id = l.repository_item_id and i.institution_id = l.institution_id
                where l.institution_id = ? and l.borrower_account_id = ?
                order by l.borrowed_at desc
                """, tenant.toString(), actor.toString());
        List<LibraryExtensionsDtos.DigitalLoanResponse> result = new ArrayList<>();
        for (var row : rows) {
            result.add(new LibraryExtensionsDtos.DigitalLoanResponse(
                UUID.fromString(String.valueOf(row.get("id"))),
                UUID.fromString(String.valueOf(row.get("repository_item_id"))),
                String.valueOf(row.get("title")),
                UUID.fromString(String.valueOf(row.get("borrower_account_id"))),
                row.get("borrower_label") == null ? null : String.valueOf(row.get("borrower_label")),
                toLocalDateTime(row.get("borrowed_at")), toLocalDateTime(row.get("due_at")),
                toLocalDateTime(row.get("returned_at")), String.valueOf(row.get("status"))));
        }
        return List.copyOf(result);
    }

    private static java.time.LocalDateTime toLocalDateTime(Object value) {
        if (value == null) return null;
        if (value instanceof java.sql.Timestamp timestamp) return timestamp.toLocalDateTime();
        if (value instanceof java.time.LocalDateTime dateTime) return dateTime;
        return java.time.LocalDateTime.parse(String.valueOf(value).replace(' ', 'T'));
    }

    private String normalizeIsbn(String value) {
        if (value == null) throw new IllegalArgumentException("ISBN is required");
        String isbn = value.replace("-", "").replace(" ", "").trim().toUpperCase(Locale.ROOT);
        boolean valid = isbn.length() == 13 && isbn.chars().allMatch(Character::isDigit)
            ? validIsbn13(isbn)
            : isbn.length() == 10 && isbn.substring(0, 9).chars().allMatch(Character::isDigit)
                && (Character.isDigit(isbn.charAt(9)) || isbn.charAt(9) == 'X') && validIsbn10(isbn);
        if (!valid) throw new IllegalArgumentException("ISBN checksum is invalid");
        return isbn;
    }

    private boolean validIsbn13(String isbn) {
        int sum = 0;
        for (int i = 0; i < 12; i++) sum += Character.digit(isbn.charAt(i), 10) * (i % 2 == 0 ? 1 : 3);
        return (10 - sum % 10) % 10 == Character.digit(isbn.charAt(12), 10);
    }

    private boolean validIsbn10(String isbn) {
        int sum = 0;
        for (int i = 0; i < 9; i++) sum += Character.digit(isbn.charAt(i), 10) * (10 - i);
        int check = isbn.charAt(9) == 'X' ? 10 : Character.digit(isbn.charAt(9), 10);
        return (sum + check) % 11 == 0;
    }

    private Integer parseYear(String date) {
        if (date == null) return null;
        try {
            return Integer.valueOf(date.substring(0, 4));
        } catch (RuntimeException ignored) {
            return null;
        }
    }

    private LibraryExtensionsDtos.IsbnMetadataResponse fallbackLookup(String isbn, boolean openLibraryFirst) {
        try {
            return openLibraryFirst ? lookupOpenLibrary(isbn) : lookupGoogleBooks(isbn);
        } catch (RuntimeException primaryFailure) {
            try {
                return openLibraryFirst ? lookupGoogleBooks(isbn) : lookupOpenLibrary(isbn);
            } catch (RuntimeException fallbackFailure) {
                throw new IllegalArgumentException("Configured ISBN metadata providers did not find this book",
                    fallbackFailure);
            }
        }
    }

    private LibraryExtensionsDtos.IsbnMetadataResponse lookupGoogleBooks(String isbn) {
        try {
            JsonNode response = restClient.get().uri(builder -> {
                var uri = builder.scheme("https").host("www.googleapis.com")
                    .path("/books/v1/volumes").queryParam("q", "isbn:" + isbn);
                if (googleBooksApiKey != null && !googleBooksApiKey.isBlank()) {
                    uri.queryParam("key", googleBooksApiKey.trim());
                }
                return uri.build();
            }).retrieve().body(JsonNode.class);
            JsonNode items = response == null ? null : response.path("items");
            if (items == null || !items.isArray() || items.isEmpty()) {
                throw new IllegalArgumentException("Google Books has no metadata for this ISBN");
            }
            JsonNode volume = items.get(0).path("volumeInfo");
            if (!volume.hasNonNull("title")) {
                throw new IllegalArgumentException("Google Books returned incomplete ISBN metadata");
            }
            List<String> authors = new ArrayList<>();
            JsonNode authorList = volume.path("authors");
            if (authorList.isArray()) {
                authorList.forEach(author -> {
                    if (authors.size() < 3 && !author.asText().isBlank()) authors.add(author.asText());
                });
            }
            return new LibraryExtensionsDtos.IsbnMetadataResponse(isbn, volume.path("title").asText(),
                authors.isEmpty() ? null : String.join(", ", authors),
                volume.path("publisher").asText(null), volume.path("edition").asText(null),
                parseYear(volume.path("publishedDate").asText(null)), "Google Books");
        } catch (RestClientResponseException ex) {
            throw new IllegalArgumentException("Google Books metadata provider request failed", ex);
        }
    }

    private LibraryExtensionsDtos.IsbnMetadataResponse lookupOpenLibrary(String isbn) {
        try {
            JsonNode book = restClient.get()
                .uri("https://openlibrary.org/isbn/{isbn}.json", isbn)
                .retrieve().onStatus(HttpStatusCode::isError,
                    (request, response) -> { throw new IllegalArgumentException("Open Library ISBN was not found"); })
                .body(JsonNode.class);
            if (book == null || !book.hasNonNull("title")) {
                throw new IllegalArgumentException("Open Library has no metadata for this ISBN");
            }
            String publisher = book.path("publishers").isArray() && !book.path("publishers").isEmpty()
                ? book.path("publishers").get(0).asText() : null;
            List<String> authors = new ArrayList<>();
            JsonNode authorReferences = book.path("authors");
            if (authorReferences.isArray()) {
                for (JsonNode reference : authorReferences) {
                    if (authors.size() == 3) break;
                    String key = reference.path("key").asText("");
                    if (!key.matches("/authors/OL[0-9]+A")) continue;
                    try {
                        JsonNode author = restClient.get()
                            .uri(URI.create("https://openlibrary.org" + key + ".json"))
                            .retrieve().body(JsonNode.class);
                        if (author != null && author.hasNonNull("name")) authors.add(author.path("name").asText());
                    } catch (RuntimeException ignored) {
                        continue;
                    }
                }
            }
            return new LibraryExtensionsDtos.IsbnMetadataResponse(isbn, book.path("title").asText(),
                authors.isEmpty() ? null : String.join(", ", authors), publisher,
                book.path("edition_name").asText(null), parseYear(book.path("publish_date").asText(null)),
                "Open Library");
        } catch (RestClientResponseException ex) {
            throw new IllegalArgumentException("Open Library metadata provider request failed", ex);
        }
    }

    private UUID actorId() {
        var authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication != null && authentication.getPrincipal() instanceof TenantUserDetails tenantUser) {
            return tenantUser.getUserId();
        }
        throw new IllegalStateException("Authenticated tenant user is required");
    }

    private boolean hasAuthority(String authority) {
        var authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null) return false;
        return authentication.getAuthorities().stream()
            .anyMatch(granted -> authority.equals(granted.getAuthority()));
    }

    private static String clean(String value) {
        return value == null ? "" : value.trim();
    }

    private String escapeXml(String value) {
        return value.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")
            .replace("\"", "&quot;").replace("'", "&apos;");
    }
}
