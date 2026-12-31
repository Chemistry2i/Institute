package com.server.TIMS.registration.api;

import com.server.TIMS.registration.domain.RegistrationStatus;
import jakarta.validation.constraints.NotNull;

import java.util.UUID;

public final class RegistrationDtos {
    private RegistrationDtos() {}

    public record CreateRequest(@NotNull UUID studentId, @NotNull UUID courseUnitId, @NotNull UUID academicPeriodId,
                                UUID offeringId) {
        public CreateRequest(UUID studentId, UUID courseUnitId, UUID academicPeriodId) {
            this(studentId, courseUnitId, academicPeriodId, null);
        }
    }
    public record BatchCreateRequest(@jakarta.validation.constraints.NotEmpty
                                     java.util.List<@jakarta.validation.Valid CreateRequest> registrations) {}
    public record CourseRegistrationSlipResponse(UUID id, UUID courseRegistrationId, UUID studentId,
                                                  UUID academicPeriodId, UUID courseUnitId, String courseCode,
                                                  String courseName, Integer creditUnits, String status,
                                                  int versionNumber, String documentNumber, String verificationCode,
                                                  java.time.Instant issuedAt, boolean valid, String qrCodeDataUri) {}
    public record Response(UUID id, UUID studentId, UUID courseUnitId, UUID academicPeriodId,
                           UUID offeringId, RegistrationStatus status) {}
    public record StudentHistoryResponse(UUID id, String courseCode, String courseTitle, int creditUnits,
                                         String academicYear, String semester, RegistrationStatus status) {}
    public record StudentOfferingOption(UUID offeringId, UUID courseUnitId, String courseCode, String courseTitle,
                                        int creditUnits, UUID academicPeriodId, int yearOfStudy, String academicYear,
                                        String semester, String cohort) {}
    public record DashboardSummaryResponse(int activePeriods, long registeredCourses, long pendingAdds,
                                           long pendingDrops) {}
    public record StudentAddRequest(@NotNull UUID offeringId) {}
}
