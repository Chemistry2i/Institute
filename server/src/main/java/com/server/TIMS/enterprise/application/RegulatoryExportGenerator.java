package com.server.TIMS.enterprise.application;

import com.server.TIMS.enterprise.api.RegulatoryExportPack;
import com.server.TIMS.enterprise.domain.RegulatoryExport;
import com.server.TIMS.enterprise.repository.RegulatoryExportRepository;
import com.server.TIMS.reports.api.ReportDtos;
import com.server.TIMS.reports.application.ReportQueryService;
import com.server.TIMS.security.TenantContext;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.Year;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Service
public class RegulatoryExportGenerator {
    private final ReportQueryService reports;
    private final RegulatoryExportRepository exports;

    public RegulatoryExportGenerator(ReportQueryService reports, RegulatoryExportRepository exports) {
        this.reports = reports;
        this.exports = exports;
    }

    @Transactional
    public GeneratedExport generate(RegulatoryExportPack pack, ReportDtos.ReportFilter filters, String academicYear) {
        UUID institutionId = TenantContext.requireInstitutionId();
        ReportDtos.ReportData data = reports.report(pack.reportType(), filters);
        Instant generatedAt = Instant.now();
        String year = academicYear == null || academicYear.isBlank()
            ? Integer.toString(Year.now().getValue()) : academicYear.trim();
        if (!year.matches("[A-Za-z0-9][A-Za-z0-9/_-]{0,29}")) {
            throw new IllegalArgumentException("Academic year must contain at most 30 letters, numbers, slashes, underscores, or hyphens");
        }
        int recordCount = Math.toIntExact(data.reportedCount());
        RegulatoryExport export = new RegulatoryExport(pack.name(), year, recordCount,
            "Generated " + pack.name() + " CSV from " + data.title() + " report at " + generatedAt);
        export.assignInstitutionId(institutionId);
        exports.save(export);
        return new GeneratedExport(export.getId(), pack, year, data, csv(pack, year, data, generatedAt));
    }

    private byte[] csv(RegulatoryExportPack pack, String academicYear, ReportDtos.ReportData data, Instant generatedAt) {
        List<String> lines = new ArrayList<>();
        lines.add(String.join(",", List.of("export_pack", "academic_year", "institution", "generated_at",
            "academic_period_id", "programme_id", "intake", "currency", "category", "record_count",
            "amount", "passed", "failed", "source_count", "reported_count")));
        if (data.rows().isEmpty() && data.gradeDistribution().isEmpty()) {
            lines.add(row(pack, academicYear, data, generatedAt, "TOTAL", 0, BigDecimal.ZERO));
        } else {
            for (ReportDtos.ReportRow reportRow : data.rows()) {
                lines.add(row(pack, academicYear, data, generatedAt, reportRow.label(),
                    reportRow.count(), reportRow.amount()));
            }
            for (ReportDtos.ReportRow grade : data.gradeDistribution()) {
                lines.add(row(pack, academicYear, data, generatedAt, "GRADE:" + grade.label(),
                    grade.count(), grade.amount()));
            }
        }
        return String.join("\r\n", lines).concat("\r\n").getBytes(StandardCharsets.UTF_8);
    }

    private String row(RegulatoryExportPack pack, String academicYear, ReportDtos.ReportData data,
                       Instant generatedAt, String category, long count, BigDecimal amount) {
        ReportDtos.ReportFilter filters = data.filters();
        return String.join(",", List.of(
            cell(pack.name()),
            cell(academicYear),
            cell(data.institutionName()),
            cell(generatedAt.toString()),
            cell(filters.academicPeriodId() == null ? "" : filters.academicPeriodId().toString()),
            cell(filters.programmeId() == null ? "" : filters.programmeId().toString()),
            cell(filters.intake() == null ? "" : filters.intake()),
            cell(data.currency() == null ? "" : data.currency()),
            cell(category),
            Long.toString(count),
            amount == null ? "0" : amount.toPlainString(),
            Long.toString(data.passed()),
            Long.toString(data.failed()),
            Long.toString(data.sourceCount()),
            Long.toString(data.reportedCount())
        ));
    }

    private String cell(String value) {
        String safe = value == null ? "" : value;
        if (!safe.isEmpty() && "=+-@\t\r".indexOf(safe.charAt(0)) >= 0) safe = "'" + safe;
        return "\"" + safe.replace("\"", "\"\"") + "\"";
    }

    public record GeneratedExport(UUID id, RegulatoryExportPack pack, String academicYear,
                                  ReportDtos.ReportData report, byte[] csv) {}
}
