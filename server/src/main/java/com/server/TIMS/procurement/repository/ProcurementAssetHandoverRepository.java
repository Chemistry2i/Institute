package com.server.TIMS.procurement.repository;

import com.server.TIMS.procurement.domain.ProcurementAssetHandover;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface ProcurementAssetHandoverRepository extends JpaRepository<ProcurementAssetHandover, UUID> {}
