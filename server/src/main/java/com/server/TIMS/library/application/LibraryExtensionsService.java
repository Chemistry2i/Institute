package com.server.TIMS.library.application;

import com.fasterxml.jackson.databind.JsonNode;
import com.server.TIMS.audit.application.AuditService;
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

    @Value("${tims.library.isbn-lookup-enabled:false}")
    private boolean isbnLookupEnabled;

    public LibraryExtensionsService(JdbcTemplate jdbc, RestClient.Builder restClientBuilder,
                                    LibraryCopyRepository copies,
                                    AuditService audit) {
        this.jdbc = jdbc;
        this.restClient = restClientBuilder.build();
        this.copies = copies;
        this.audit = audit;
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
        try {
            JsonNode book = restClient.get()
                .uri("https://openlibrary.org/isbn/{isbn}.json", isbn)
                .retrieve().onStatus(HttpStatusCode::isError,
                    (request, response) -> { throw new IllegalArgumentException("ISBN metadata was not found"); })
                .body(JsonNode.class);
            if (book == null || !book.hasNonNull("title")) {
                throw new IllegalArgumentException("ISBN metadata was not found");
            }
            String publisher = book.path("publishers").isArray() && !book.path("publishers").isEmpty()
                ? book.path("publishers").get(0).asText() : null;
            String edition = book.path("edition_name").asText(null);
            Integer year = parseYear(book.path("publish_date").asText(null));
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
            return new LibraryExtensionsDtos.IsbnMetadataResponse(isbn,
                book.path("title").asText(), authors.isEmpty() ? null : String.join(", ", authors),
                publisher, edition, year, "Open Library");
        } catch (RestClientResponseException ex) {
            throw new IllegalArgumentException("ISBN metadata provider request failed", ex);
        }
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
            request.author().trim(), clean(request.abstractText()), request.documentUrl().trim(),
            request.embargoUntil(), request.published(),
            request.published() && (request.embargoUntil() == null || !request.embargoUntil().isAfter(LocalDate.now())));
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
            select id, title, author, abstract_text, document_url, embargo_until, published
            from library_repository_items where institution_id = ?
            order by created_at desc
            """, tenant.toString());
        LocalDate today = LocalDate.now();
        List<LibraryExtensionsDtos.RepositoryItemResponse> result = new ArrayList<>();
        for (var row : rows) {
            LocalDate embargo = row.get("embargo_until") instanceof java.sql.Date date
                ? date.toLocalDate() : null;
            boolean published = Boolean.TRUE.equals(row.get("published"));
            boolean accessible = published && (embargo == null || !embargo.isAfter(today));
            if (!manager && !accessible) continue;
            result.add(new LibraryExtensionsDtos.RepositoryItemResponse(
                UUID.fromString(String.valueOf(row.get("id"))),
                String.valueOf(row.get("title")), String.valueOf(row.get("author")),
                String.valueOf(row.get("abstract_text")), accessible
                    ? String.valueOf(row.get("document_url")) : null,
                embargo, published, accessible));
        }
        return List.copyOf(result);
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
