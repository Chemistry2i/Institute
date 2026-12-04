package com.server.TIMS.enterprise.repository;

import com.server.TIMS.enterprise.domain.ConvocationEvent;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.UUID;

public interface ConvocationEventRepository extends JpaRepository<ConvocationEvent, UUID> {
    List<ConvocationEvent> findByInstitutionIdOrderByCeremonyDateDesc(UUID institutionId);
}
