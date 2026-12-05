package com.server.TIMS.enterprise.api;

import com.server.TIMS.reports.api.ReportDtos;

public enum RegulatoryExportPack {
    NCHE_ENROLMENT(ReportDtos.ReportType.REGISTRATION),
    NCHE_EXAM_OUTCOMES(ReportDtos.ReportType.ACADEMIC_OUTCOMES),
    EMIS_ADMISSIONS(ReportDtos.ReportType.ADMISSIONS),
    TAX_FINANCE(ReportDtos.ReportType.FINANCE),
    ATTENDANCE_SUMMARY(ReportDtos.ReportType.ATTENDANCE),
    LIBRARY_CLEARANCE(ReportDtos.ReportType.LIBRARY_CLEARANCE);

    private final ReportDtos.ReportType reportType;

    RegulatoryExportPack(ReportDtos.ReportType reportType) {
        this.reportType = reportType;
    }

    public ReportDtos.ReportType reportType() {
        return reportType;
    }
}
