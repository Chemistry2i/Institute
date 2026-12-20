package com.server.TIMS.reports.application;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.server.TIMS.institution.domain.Institution;
import com.server.TIMS.institution.repository.InstitutionRepository;
import com.server.TIMS.identity.domain.UserAccount;
import com.server.TIMS.identity.repository.UserAccountRepository;
import com.server.TIMS.notifications.application.BrandedEmailTemplateRenderer;
import com.server.TIMS.reports.api.ReportDtos;
import com.server.TIMS.reports.domain.ReportSchedule;
import com.server.TIMS.reports.repository.ReportScheduleRepository;
import com.server.TIMS.security.TenantContext;
import com.server.TIMS.security.TenantUserDetails;
import com.lowagie.text.Document;
import com.lowagie.text.DocumentException;
import com.lowagie.text.Paragraph;
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.PdfWriter;
import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.PageRequest;
import org.springframework.mail.MailException;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

@Service
public class ReportScheduleService {
    private final ReportScheduleRepository schedules;
    private final ReportQueryService reports;
    private final ReportAccessPolicy accessPolicy;
    private final UserAccountRepository users;
    private final InstitutionRepository institutions;
    private final ObjectMapper objectMapper;
    private final ObjectProvider<JavaMailSender> mailSenders;
    private final String fromAddress;
    private BrandedEmailTemplateRenderer templateRenderer;

    public ReportScheduleService(ReportScheduleRepository schedules, ReportQueryService reports,
                                 ReportAccessPolicy accessPolicy, InstitutionRepository institutions,
                                 UserAccountRepository users, ObjectMapper objectMapper,
                                 ObjectProvider<JavaMailSender> mailSenders,
                                 @Value("${app.mail.from:no-reply@tims.local}") String fromAddress) {
        this.schedules = schedules;
        this.reports = reports;
        this.accessPolicy = accessPolicy;
        this.institutions = institutions;
        this.users = users;
        this.objectMapper = objectMapper;
        this.mailSenders = mailSenders;
        this.fromAddress = fromAddress;
    }

    @org.springframework.beans.factory.annotation.Autowired(required = false)
    public void setTemplateRenderer(BrandedEmailTemplateRenderer templateRenderer) {
        this.templateRenderer = templateRenderer;
    }

    @Transactional(readOnly = true)
    public List<ReportDtos.ScheduleResponse> list() {
        UUID institutionId = TenantContext.requireInstitutionId();
        return schedules.findAllByInstitutionIdOrderByNextRunAtAsc(institutionId).stream()
            .filter(schedule -> accessPolicy.canRead(schedule.getReportType()))
            .map(this::response).toList();
    }

    @Transactional
    public ReportDtos.ScheduleResponse create(ReportDtos.ScheduleRequest request) {
        accessPolicy.assertCanRead(request.reportType());
        UUID institutionId = TenantContext.requireInstitutionId();
        Instant now = Instant.now();
        Institution institution = institutions.findById(institutionId)
            .orElseThrow(() -> new IllegalStateException("Current institution is unavailable"));
        Instant firstDelivery = request.startsAt().atZone(ZoneId.of(institution.getTimezone())).toInstant();
        if (!firstDelivery.isAfter(now)) {
            throw new IllegalArgumentException("The first report delivery must be scheduled for a future time");
        }
        ReportDtos.ReportFilter filters = request.filters() == null
            ? new ReportDtos.ReportFilter(null, null, null, null, null, null) : request.filters();
        ReportDtos.ReportFilter normalizedFilters = reports.report(request.reportType(), filters).filters();
        List<String> recipients = new ArrayList<>(new LinkedHashSet<>(request.recipients().stream()
            .map(String::trim).map(value -> value.toLowerCase(Locale.ROOT)).toList()));
        try {
            ReportSchedule schedule = new ReportSchedule(request.reportType(),
                objectMapper.writeValueAsString(normalizedFilters), objectMapper.writeValueAsString(recipients),
                request.frequency(), request.format(), firstDelivery, actorId());
            schedule.assignInstitutionId(institutionId);
            return response(schedules.save(schedule));
        } catch (JsonProcessingException exception) {
            throw new IllegalStateException("Could not save report schedule filters", exception);
        }
    }

    @Transactional
    public ReportDtos.ScheduleResponse cancel(UUID id) {
        UUID institutionId = TenantContext.requireInstitutionId();
        ReportSchedule schedule = schedules.findByIdAndInstitutionId(id, institutionId)
            .orElseThrow(() -> new IllegalArgumentException("Report schedule not found"));
        accessPolicy.assertCanRead(schedule.getReportType());
        schedule.cancel();
        return response(schedule);
    }

    @Transactional
    public ReportDtos.ScheduleResponse resume(UUID id) {
        UUID institutionId = TenantContext.requireInstitutionId();
        ReportSchedule schedule = schedules.findByIdAndInstitutionId(id, institutionId)
            .orElseThrow(() -> new IllegalArgumentException("Report schedule not found"));
        accessPolicy.assertCanRead(schedule.getReportType());
        Institution institution = institutions.findById(institutionId)
            .orElseThrow(() -> new IllegalStateException("Scheduled report institution is unavailable"));
        Instant now = Instant.now();
        schedule.resume(nextRun(schedule, now, ZoneId.of(institution.getTimezone())));
        return response(schedule);
    }

    @Transactional
    public ReportDtos.ScheduleResponse runNow(UUID id) {
        UUID institutionId = TenantContext.requireInstitutionId();
        ReportSchedule schedule = schedules.findByIdAndInstitutionId(id, institutionId)
            .orElseThrow(() -> new IllegalArgumentException("Report schedule not found"));
        accessPolicy.assertCanRead(schedule.getReportType());
        Instant now = Instant.now();
        try {
            Institution institution = institutions.findById(institutionId)
                .orElseThrow(() -> new IllegalStateException("Scheduled report institution is unavailable"));
            ReportDtos.ReportFilter filters = objectMapper.readValue(schedule.getFiltersJson(),
                ReportDtos.ReportFilter.class);
            ReportDtos.ReportData data = reports.report(schedule.getReportType(), filters);
            List<String> recipients = objectMapper.readValue(schedule.getRecipientsJson(),
                objectMapper.getTypeFactory().constructCollectionType(List.class, String.class));
            sendReport(institution.getName(), recipients, data, schedule.getFormat());
            schedule.delivered(now, nextRun(schedule, now, ZoneId.of(institution.getTimezone())));
        } catch (JsonProcessingException | RuntimeException exception) {
            String reason = exception.getMessage() == null ? "Report delivery failed." : exception.getMessage();
            schedule.failed(reason.substring(0, Math.min(reason.length(), 1000)), now.plusSeconds(300));
        }
        return response(schedule);
    }

    @Transactional
    public void processDue(Instant now) {
        for (ReportSchedule schedule : schedules.lockDueSchedules(now, PageRequest.of(0, 25))) {
            UUID institutionId = schedule.getInstitutionId();
            TenantContext.setInstitutionId(institutionId);
            try {
                UserAccount creator = users.findByIdAndInstitutionId(schedule.getCreatedBy(), institutionId)
                    .orElse(null);
                if (creator == null || !accessPolicy.canRead(creator, schedule.getReportType())) {
                    schedule.suspend("Schedule paused because its creator is no longer authorized for this report");
                    continue;
                }
                Institution institution = institutions.findById(institutionId)
                    .orElseThrow(() -> new IllegalStateException("Scheduled report institution is unavailable"));
                ReportDtos.ReportFilter filters = objectMapper.readValue(schedule.getFiltersJson(),
                    ReportDtos.ReportFilter.class);
                ReportDtos.ReportData data = reports.report(schedule.getReportType(), filters);
                List<String> recipients = objectMapper.readValue(schedule.getRecipientsJson(),
                    objectMapper.getTypeFactory().constructCollectionType(List.class, String.class));
                sendReport(institution.getName(), recipients, data, schedule.getFormat());
                schedule.delivered(now, nextRun(schedule, now, ZoneId.of(institution.getTimezone())));
            } catch (JsonProcessingException | RuntimeException exception) {
                String reason = exception.getMessage() == null ? "Report delivery failed." : exception.getMessage();
                schedule.failed(reason.substring(0, Math.min(reason.length(), 1000)), now.plusSeconds(300));
            } finally {
                TenantContext.clear();
            }
        }
    }

    private void sendReport(String institutionName, List<String> recipients, ReportDtos.ReportData data,
                            ReportDtos.ReportFormat format) {
        JavaMailSender sender = mailSenders.getIfAvailable();
        if (sender == null) {
            throw new IllegalStateException("SMTP email delivery is not configured");
        }
        MimeMessage message = sender.createMimeMessage();
        try {
            MimeMessageHelper helper = new MimeMessageHelper(message, true, StandardCharsets.UTF_8.name());
            helper.setFrom(fromAddress);
            helper.setTo(recipients.toArray(String[]::new));
            String subject = institutionName + " " + data.title() + " report";
            String plainBody = "Attached is the scheduled " + data.title().toLowerCase()
                + " report for " + institutionName + ".\n\n"
                + "Filters: " + filterSummary(data.filters()) + "\n"
                + "Source rows: " + data.sourceCount() + "\n"
                + "Reported rows: " + data.reportedCount() + "\n"
                + "Reconciled: " + (data.reconciled() ? "yes" : "no");
            helper.setSubject(subject);
            if (templateRenderer != null) {
                helper.setText(plainBody, templateRenderer.renderHtml(subject, plainBody, institutionName));
            } else {
                helper.setText(plainBody);
            }
            byte[] attachment = format == ReportDtos.ReportFormat.CSV
                ? csv(data).getBytes(StandardCharsets.UTF_8) : pdf(data);
            helper.addAttachment(fileName(data.type(), format), new ByteArrayResource(attachment),
                format == ReportDtos.ReportFormat.CSV ? "text/csv; charset=UTF-8" : "application/pdf");
            sender.send(message);
        } catch (MessagingException | MailException | DocumentException | IOException exception) {
            throw new IllegalStateException("Scheduled report email could not be sent", exception);
        }
    }

    private String csv(ReportDtos.ReportData data) {
        List<String> lines = new ArrayList<>();
        lines.add(csvCell("Report") + "," + csvCell(data.title()));
        lines.add(csvCell("Institution") + "," + csvCell(data.institutionName()));
        lines.add(csvCell("Generated at") + "," + csvCell(data.generatedAt()));
        lines.add(csvCell("Filters") + "," + csvCell(filterSummary(data.filters())));
        lines.add(csvCell("Source rows") + "," + data.sourceCount());
        lines.add(csvCell("Reported rows") + "," + data.reportedCount());
        lines.add(csvCell("Reconciled") + "," + data.reconciled());
        if (data.type() == ReportDtos.ReportType.FINANCE) {
            lines.add(csvCell("Invoice amount total") + "," + data.sourceAmountTotal());
            lines.add(csvCell("Ledger balance") + "," + data.ledgerBalance());
        } else if (data.type() == ReportDtos.ReportType.STAFF_WORKLOAD) {
            lines.add(csvCell("Source workload hours") + "," + data.sourceAmountTotal());
            lines.add(csvCell("Workload hours total") + "," + data.amountTotal());
        }
        lines.add("");
        lines.add("Status,Count,Amount");
        for (ReportDtos.ReportRow row : data.rows()) {
            lines.add(csvCell(row.label()) + "," + row.count() + ","
                + (row.amount() == null ? "" : row.amount()));
        }
        if (!data.gradeDistribution().isEmpty()) {
            lines.add("");
            lines.add("Published grade,Count");
            for (ReportDtos.ReportRow row : data.gradeDistribution()) {
                lines.add(csvCell(row.label()) + "," + row.count());
            }
        }
        return String.join("\r\n", lines);
    }

    private String csvCell(Object value) {
        String text = String.valueOf(value == null ? "" : value);
        if (text.matches("^[\\u0000-\\u0020]*[=+@-].*")) text = "'" + text;
        return "\"" + text.replace("\"", "\"\"") + "\"";
    }

    private byte[] pdf(ReportDtos.ReportData data) throws DocumentException, IOException {
        ByteArrayOutputStream output = new ByteArrayOutputStream();
        Document document = new Document();
        PdfWriter.getInstance(document, output);
        document.open();
        document.add(new Paragraph(data.institutionName()));
        document.add(new Paragraph(data.title()));
        document.add(new Paragraph("Generated: " + data.generatedAt()));
        document.add(new Paragraph("Filters: " + filterSummary(data.filters())));
        document.add(new Paragraph("Source records: " + data.sourceCount()
            + " · Reported records: " + data.reportedCount()
            + " · Reconciled: " + (data.reconciled() ? "yes" : "no")));
        if (data.type() == ReportDtos.ReportType.FINANCE) {
            document.add(new Paragraph("Invoice total: " + data.currency() + " " + data.amountTotal()
                + " · Ledger balance: " + data.currency() + " " + data.ledgerBalance()));
        } else if (data.type() == ReportDtos.ReportType.STAFF_WORKLOAD) {
            document.add(new Paragraph("Workload hours: " + data.amountTotal()
                + " · Source total: " + data.sourceAmountTotal()));
        }
        PdfPTable table = new PdfPTable(3);
        table.setWidthPercentage(100);
        table.addCell("Status / category");
        table.addCell("Records");
        table.addCell(data.type() == ReportDtos.ReportType.STAFF_WORKLOAD ? "Workload hours" : "Amount");
        for (ReportDtos.ReportRow row : data.rows()) {
            table.addCell(row.label());
            table.addCell(Long.toString(row.count()));
            table.addCell(row.amount() == null ? "" : row.amount().toPlainString());
        }
        document.add(table);
        if (!data.gradeDistribution().isEmpty()) {
            document.add(new Paragraph("Published grade distribution"));
            PdfPTable grades = new PdfPTable(2);
            grades.setWidthPercentage(60);
            grades.addCell("Grade");
            grades.addCell("Results");
            for (ReportDtos.ReportRow row : data.gradeDistribution()) {
                grades.addCell(row.label());
                grades.addCell(Long.toString(row.count()));
            }
            document.add(grades);
        }
        document.close();
        return output.toByteArray();
    }

    private String fileName(ReportDtos.ReportType type, ReportDtos.ReportFormat format) {
        return type.name().toLowerCase().replace('_', '-') + "-report."
            + format.name().toLowerCase(Locale.ROOT);
    }

    private String filterSummary(ReportDtos.ReportFilter filters) {
        List<String> selected = new ArrayList<>();
        if (filters.academicPeriodId() != null) selected.add("Academic period " + filters.academicPeriodId());
        if (filters.programmeId() != null) selected.add("Programme " + filters.programmeId());
        if (filters.currency() != null) selected.add("Currency " + filters.currency());
        if (filters.intake() != null) selected.add("Intake " + filters.intake());
        if (filters.from() != null) selected.add("From " + filters.from());
        if (filters.to() != null) selected.add("To " + filters.to());
        return selected.isEmpty() ? "All matching records" : String.join("; ", selected);
    }

    private Instant nextRun(ReportSchedule schedule, Instant now, ZoneId zone) {
        ZonedDateTime local = now.atZone(zone);
        ZonedDateTime next = switch (schedule.getFrequency()) {
            case DAILY -> local.plusDays(1);
            case WEEKLY -> local.plusWeeks(1);
            case MONTHLY -> local.plusMonths(1);
        };
        return next.toInstant();
    }

    private ReportDtos.ScheduleResponse response(ReportSchedule schedule) {
        try {
            ReportDtos.ReportFilter filters = objectMapper.readValue(schedule.getFiltersJson(),
                ReportDtos.ReportFilter.class);
            List<String> recipients = objectMapper.readValue(schedule.getRecipientsJson(),
                objectMapper.getTypeFactory().constructCollectionType(List.class, String.class));
            return new ReportDtos.ScheduleResponse(schedule.getId(), schedule.getReportType(), filters, recipients,
                schedule.getFormat(), schedule.getFrequency(), schedule.getNextRunAt(), schedule.isActive(), schedule.getLastRunAt(),
                schedule.getLastError(), schedule.getCreatedAt());
        } catch (JsonProcessingException exception) {
            throw new IllegalStateException("Stored report schedule is invalid", exception);
        }
    }

    private UUID actorId() {
        Object principal = SecurityContextHolder.getContext().getAuthentication().getPrincipal();
        if (principal instanceof TenantUserDetails tenantUser) return tenantUser.getUserId();
        throw new IllegalStateException("Authenticated account is unavailable");
    }
}
