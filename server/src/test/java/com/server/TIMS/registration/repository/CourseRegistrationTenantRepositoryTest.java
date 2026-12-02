package com.server.TIMS.registration.repository;

import com.server.TIMS.registration.domain.CourseRegistration;
import com.server.TIMS.registration.domain.RegistrationStatus;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
class CourseRegistrationTenantRepositoryTest {
    @Autowired
    private CourseRegistrationRepository registrations;

    @Test
    void registrationQueriesOnlyReturnRowsForTheRequestedInstitution() {
        UUID institutionId = UUID.randomUUID();
        UUID otherInstitutionId = UUID.randomUUID();
        UUID studentId = UUID.randomUUID();
        UUID courseId = UUID.randomUUID();
        UUID periodId = UUID.randomUUID();
        UUID otherPeriodId = UUID.randomUUID();
        CourseRegistration registration = registration(institutionId, studentId, courseId, periodId);
        CourseRegistration otherTenantRegistration = registration(otherInstitutionId, studentId, courseId, otherPeriodId);
        registrations.saveAndFlush(registration);
        registrations.saveAndFlush(otherTenantRegistration);

        assertThat(registrations.findByInstitutionIdAndStudentIdAndAcademicPeriodIdAndStatus(
            institutionId, studentId, periodId, RegistrationStatus.REGISTERED))
            .extracting(CourseRegistration::getId)
            .containsExactly(registration.getId());
        assertThat(registrations.existsByInstitutionIdAndStudentIdAndCourseUnitIdAndAcademicPeriodIdAndStatus(
            institutionId, studentId, courseId, otherPeriodId, RegistrationStatus.REGISTERED))
            .isFalse();
    }

    private CourseRegistration registration(UUID institutionId, UUID studentId, UUID courseId, UUID periodId) {
        CourseRegistration registration = new CourseRegistration(studentId, courseId, periodId);
        registration.assignInstitutionId(institutionId);
        return registration;
    }
}
