package com.server.TIMS.library.repository;

import com.server.TIMS.library.domain.LibraryClearance;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface LibraryClearanceRepository extends JpaRepository<LibraryClearance, UUID> {
    Page<LibraryClearance> findAllByInstitutionIdOrderByCheckedAtDesc(UUID institutionId, Pageable pageable);
}
