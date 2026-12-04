package com.server.TIMS.identity.repository;

import com.server.TIMS.identity.domain.StaffContractAlert;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface StaffContractAlertRepository extends JpaRepository<StaffContractAlert, UUID> {
    boolean existsByInstitutionIdAndContractIdAndAlertTypeAndAlertDate(
        UUID institutionId, UUID contractId, String alertType, java.time.LocalDate alertDate);
    List<StaffContractAlert> findAllByInstitutionIdOrderByAlertDateAsc(UUID institutionId);
}
