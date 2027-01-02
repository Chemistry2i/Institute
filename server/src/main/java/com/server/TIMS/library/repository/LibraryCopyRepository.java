package com.server.TIMS.library.repository;

import com.server.TIMS.library.domain.LibraryCopy;
import com.server.TIMS.library.domain.LibraryCopyStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import jakarta.persistence.LockModeType;
import java.util.Optional;
import java.util.List;
import java.util.UUID;

public interface LibraryCopyRepository extends JpaRepository<LibraryCopy, UUID> {
    boolean existsByInstitutionIdAndBarcodeIgnoreCase(UUID institutionId, String barcode);
    @Query("select lower(copy.barcode) from LibraryCopy copy where copy.institutionId = :institutionId and lower(copy.barcode) in :barcodes")
    List<String> findExistingBarcodes(@Param("institutionId") UUID institutionId,
                                      @Param("barcodes") List<String> barcodes);
    Optional<LibraryCopy> findByBarcodeIgnoreCaseAndInstitutionId(String barcode, UUID institutionId);
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select copy from LibraryCopy copy where lower(copy.barcode) = lower(:barcode) and copy.institutionId = :institutionId")
    Optional<LibraryCopy> lockByBarcodeAndInstitutionId(@Param("barcode") String barcode, @Param("institutionId") UUID institutionId);
    Optional<LibraryCopy> findByIdAndInstitutionId(UUID id, UUID institutionId);
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select copy from LibraryCopy copy where copy.id = :id and copy.institutionId = :institutionId")
    Optional<LibraryCopy> findByIdAndInstitutionIdForUpdate(
        @Param("id") UUID id, @Param("institutionId") UUID institutionId);
    Page<LibraryCopy> findAllByInstitutionIdAndCatalogueItemId(UUID institutionId, UUID catalogueItemId, Pageable pageable);
    Page<LibraryCopy> findAllByInstitutionIdAndCatalogueItemIdAndStatus(
        UUID institutionId, UUID catalogueItemId, LibraryCopyStatus status, Pageable pageable);
    long countByInstitutionIdAndCatalogueItemIdAndStatus(UUID institutionId, UUID catalogueItemId, LibraryCopyStatus status);
    long countByInstitutionIdAndStatus(UUID institutionId, LibraryCopyStatus status);
}
