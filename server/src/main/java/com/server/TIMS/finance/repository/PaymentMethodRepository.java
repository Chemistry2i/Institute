package com.server.TIMS.finance.repository;

import com.server.TIMS.finance.domain.PaymentMethod;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface PaymentMethodRepository extends JpaRepository<PaymentMethod, UUID> {
    Optional<PaymentMethod> findByInstitutionIdAndCodeIgnoreCase(UUID institutionId, String code);
    List<PaymentMethod> findAllByInstitutionIdOrderBySortOrderAsc(UUID institutionId);
    List<PaymentMethod> findAllByInstitutionIdAndActiveTrue(UUID institutionId);
    List<PaymentMethod> findAllByInstitutionIdAndChannelType(UUID institutionId, String channelType);
}