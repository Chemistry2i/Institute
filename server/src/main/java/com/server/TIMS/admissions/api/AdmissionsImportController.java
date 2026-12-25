package com.server.TIMS.admissions.api;

import com.server.TIMS.academic.domain.Programme;
import com.server.TIMS.academic.repository.ProgrammeRepository;
import com.server.TIMS.admissions.domain.AdmissionApplication;
import com.server.TIMS.admissions.domain.AdmissionIntake;
import com.server.TIMS.admissions.repository.AdmissionApplicationRepository;
import com.server.TIMS.admissions.repository.AdmissionIntakeRepository;
import com.server.TIMS.audit.application.AuditService;
import com.server.TIMS.security.TenantContext;
import com.server.TIMS.security.TenantUserDetails;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HexFormat;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/admissions/applications")
public class AdmissionsImportController {
    private static final long MAX_CSV_SIZE = 10_000_000L;
    private static final int MAX_ROWS = 500;
    private static final SecureRandom RANDOM = new SecureRandom();
    private static final List<String> REQUIRED_COLUMNS = List.of(
        "firstName", "lastName", "email", "phone", "dateOfBirth", "gender",
        "nationality", "intake", "studyMode", "programmeCode"
    );

    private final AdmissionApplicationRepository applications;
    private final AdmissionIntakeRepository intakes;
    private final ProgrammeRepository programmes;
    private final AuditService audit;

    public AdmissionsImportController(AdmissionApplicationRepository applications,
                                      AdmissionIntakeRepository intakes,
                                      ProgrammeRepository programmes,
                                      AuditService audit) {
        this.applications = applications;
        this.intakes = intakes;
        this.programmes = programmes;
        this.audit = audit;
    }

    @PostMapping(value = "/import", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("hasAnyAuthority('admissions:intake:manage', 'administration:manage')")
    @Transactional
    public ResponseEntity<ImportApplicationsResult> importApplications(@RequestParam("file") MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException("Upload a non-empty CSV file");
        }
        if (file.getSize() > MAX_CSV_SIZE) {
            throw new IllegalArgumentException("Import CSV file must be smaller than 2 MB");
        }
        String fileName = file.getOriginalFilename() == null ? "" : file.getOriginalFilename().toLowerCase(Locale.ROOT);
        if (!fileName.endsWith(".csv")) {
            throw new IllegalArgumentException("Only .csv files are supported for application import");
        }

        UUID institutionId = TenantContext.requireInstitutionId();
        UUID actor = actorId();
        List<String> errors = new ArrayList<>();
        int totalRows = 0;
        int importedCount = 0;
        int skippedCount = 0;

        try (BufferedReader reader = new BufferedReader(new InputStreamReader(file.getInputStream(), StandardCharsets.UTF_8))) {
            String headerLine = reader.readLine();
            if (headerLine == null || headerLine.isBlank()) {
                throw new IllegalArgumentException("CSV file is missing a header row");
            }
            if (headerLine.startsWith("\uFEFF")) headerLine = headerLine.substring(1);
            List<String> headers = parseCsvLine(headerLine).stream().map(String::trim).toList();
            Map<String, Integer> colIndex = new HashMap<>();
            for (int i = 0; i < headers.size(); i++) {
                colIndex.put(headers.get(i).toLowerCase(Locale.ROOT), i);
            }
            List<String> missing = REQUIRED_COLUMNS.stream()
                .filter(col -> !colIndex.containsKey(col.toLowerCase(Locale.ROOT)))
                .toList();
            if (!missing.isEmpty()) {
                throw new IllegalArgumentException("CSV is missing required column(s): " + String.join(", ", missing));
            }

            String line;
            int rowNumber = 1;
            while ((line = reader.readLine()) != null) {
                if (line.isBlank()) continue;
                rowNumber++;
                totalRows++;
                if (totalRows > MAX_ROWS) {
                    errors.add("Row " + rowNumber + ": Maximum of " + MAX_ROWS + " rows per import exceeded.");
                    skippedCount++;
                    break;
                }
                try {
                    List<String> cols = parseCsvLine(line);
                    String firstName = value(cols, colIndex, "firstName");
                    String lastName = value(cols, colIndex, "lastName");
                    String email = value(cols, colIndex, "email").toLowerCase(Locale.ROOT);
                    String phone = value(cols, colIndex, "phone").replaceAll("[\\s()-]", "");
                    String dobRaw = value(cols, colIndex, "dateOfBirth");
                    String gender = value(cols, colIndex, "gender");
                    String nationality = value(cols, colIndex, "nationality");
                    String intakeName = value(cols, colIndex, "intake");
                    String studyMode = value(cols, colIndex, "studyMode");
                    String programmeCode = value(cols, colIndex, "programmeCode");

                    if (firstName.isBlank() || lastName.isBlank() || email.isBlank() || phone.isBlank()
                        || dobRaw.isBlank() || intakeName.isBlank() || programmeCode.isBlank()) {
                        throw new IllegalArgumentException("Required field is empty");
                    }
                    LocalDate dob = LocalDate.parse(dobRaw);
                    AdmissionIntake intake = intakes.findByInstitutionIdAndNameIgnoreCase(institutionId, intakeName)
                        .orElseThrow(() -> new IllegalArgumentException("Intake not found: " + intakeName));
                    Programme programme = programmes.findByInstitutionIdAndCodeIgnoreCase(institutionId, programmeCode)
                        .orElseThrow(() -> new IllegalArgumentException("Programme code not found: " + programmeCode));

                    if (!applications.findDuplicateApplicants(institutionId, email, phone, null, null).isEmpty()) {
                        throw new IllegalArgumentException("Duplicate applicant (email or phone already exists): " + email);
                    }

                    String reference = "APP-" + LocalDate.now().getYear() + "-" + randomHex(6);
                    String tokenHash = randomHex(32);
                    AdmissionApplication app = new AdmissionApplication(
                        reference, tokenHash, firstName, null, lastName, email, phone, dob,
                        gender.isBlank() ? "Not specified" : gender,
                        nationality.isBlank() ? "Ugandan" : nationality,
                        value(cols, colIndex, "district"),
                        value(cols, colIndex, "location").isBlank() ? "Not provided" : value(cols, colIndex, "location"),
                        value(cols, colIndex, "kinFirstName").isBlank() ? "Not provided" : value(cols, colIndex, "kinFirstName"),
                        null,
                        value(cols, colIndex, "kinLastName").isBlank() ? "Not provided" : value(cols, colIndex, "kinLastName"),
                        value(cols, colIndex, "kinRelationship").isBlank() ? "Guardian" : value(cols, colIndex, "kinRelationship"),
                        value(cols, colIndex, "kinPhone").isBlank() ? phone : value(cols, colIndex, "kinPhone"),
                        value(cols, colIndex, "kinEmail").isBlank() ? null : value(cols, colIndex, "kinEmail"),
                        value(cols, colIndex, "previousInstitution").isBlank() ? "Not provided" : value(cols, colIndex, "previousInstitution"),
                        value(cols, colIndex, "qualification").isBlank() ? "UACE" : value(cols, colIndex, "qualification"),
                        parseIntOrDefault(value(cols, colIndex, "completionYear"), LocalDate.now().getYear() - 1),
                        intake.getName(),
                        studyMode.isBlank() ? "FULL_TIME" : studyMode
                    );
                    app.assignInstitutionId(institutionId);
                    BigDecimal fee = intake.getApplicationFeeAmount() == null ? BigDecimal.ZERO : intake.getApplicationFeeAmount();
                    app.setApplicationFee(fee, "UGX");
                    if (fee.signum() == 0) {
                        app.verifyApplicationFee();
                    }
                    app.addChoice(programme, 1);
                    app.record("Imported from CSV batch by staff", "STAFF", actor);
                    applications.save(app);
                    audit.record(actor, "IMPORT_APPLICATION", "ADMISSION_APPLICATION", app.getId().toString(), reference);
                    importedCount++;
                } catch (RuntimeException ex) {
                    skippedCount++;
                    errors.add("Row " + rowNumber + ": " + (ex.getMessage() == null ? "Invalid row" : ex.getMessage()));
                }
            }
        } catch (IOException ex) {
            throw new IllegalArgumentException("Could not read uploaded CSV file", ex);
        }

        audit.record(actor, "IMPORT_APPLICATIONS_BATCH", "ADMISSION_APPLICATION",
            institutionId.toString(), "Imported " + importedCount + " of " + totalRows + " rows");
        return ResponseEntity.status(HttpStatus.OK)
            .body(new ImportApplicationsResult(totalRows, importedCount, skippedCount, errors));
    }

    private String value(List<String> cols, Map<String, Integer> colIndex, String name) {
        Integer idx = colIndex.get(name.toLowerCase(Locale.ROOT));
        if (idx == null || idx >= cols.size() || cols.get(idx) == null) return "";
        return cols.get(idx).trim();
    }

    private int parseIntOrDefault(String raw, int fallback) {
        if (raw == null || raw.isBlank()) return fallback;
        try {
            return Integer.parseInt(raw.trim());
        } catch (NumberFormatException ignored) {
            return fallback;
        }
    }

    private String randomHex(int bytes) {
        byte[] buffer = new byte[bytes];
        RANDOM.nextBytes(buffer);
        return HexFormat.of().withUpperCase().formatHex(buffer);
    }

    private UUID actorId() {
        var auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && auth.getPrincipal() instanceof TenantUserDetails user) {
            return user.getUserId();
        }
        return null;
    }

    private List<String> parseCsvLine(String line) {
        List<String> out = new ArrayList<>();
        StringBuilder current = new StringBuilder();
        boolean inQuotes = false;
        for (int i = 0; i < line.length(); i++) {
            char ch = line.charAt(i);
            if (ch == '"') {
                if (inQuotes && i + 1 < line.length() && line.charAt(i + 1) == '"') {
                    current.append('"');
                    i++;
                } else {
                    inQuotes = !inQuotes;
                }
            } else if (ch == ',' && !inQuotes) {
                out.add(current.toString());
                current.setLength(0);
            } else {
                current.append(ch);
            }
        }
        out.add(current.toString());
        return out;
    }

    public record ImportApplicationsResult(
        int totalRows,
        int importedCount,
        int skippedCount,
        List<String> errors
    ) {}
}
