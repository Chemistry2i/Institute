package com.server.TIMS.finance.repository;

import com.server.TIMS.finance.domain.PaymentProviderEvent;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface PaymentProviderEventRepository extends JpaRepository<PaymentProviderEvent, UUID> {
    Optional<PaymentProviderEvent> findByInstitutionIdAndProviderAndProviderEventId(
        UUID institutionId, String provider, String providerEventId);
}
