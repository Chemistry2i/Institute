package com.server.TIMS.identity.repository;

import com.server.TIMS.identity.domain.Role;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface RoleRepository extends JpaRepository<Role, String> {
    boolean existsByPermissions_Code(String permissionCode);
    boolean existsByInstitutionIdAndDisplayNameIgnoreCase(UUID institutionId, String displayName);
    List<Role> findAllByInstitutionIdIsNullOrInstitutionId(UUID institutionId);
}
