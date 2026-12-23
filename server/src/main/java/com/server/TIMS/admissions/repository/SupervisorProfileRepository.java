package com.server.TIMS.admissions.repository;

import com.server.TIMS.admissions.domain.SupervisorProfile;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.UUID;

public interface SupervisorProfileRepository extends JpaRepository<SupervisorProfile, UUID> {
}
