package com.server.TIMS.enterprise.repository;

import com.server.TIMS.enterprise.domain.GlAccount;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface GlAccountRepository extends JpaRepository<GlAccount, UUID> {
    List<GlAccount> findByInstitutionIdOrderByAccountCodeAsc(UUID institutionId);
    Optional<GlAccount> findByInstitutionIdAndAccountCodeIgnoreCase(UUID institutionId, String accountCode);
}
