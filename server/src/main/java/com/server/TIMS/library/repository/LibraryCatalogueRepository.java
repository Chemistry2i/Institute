package com.server.TIMS.library.repository;

import com.server.TIMS.library.domain.LibraryCatalogueItem;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.UUID;

public interface LibraryCatalogueRepository extends JpaRepository<LibraryCatalogueItem, UUID> {
    @Query("""
        select item from LibraryCatalogueItem item
        where item.institutionId = :institutionId
          and (:query = '' or lower(item.title) like lower(concat('%', :query, '%'))
            or lower(item.author) like lower(concat('%', :query, '%'))
            or lower(coalesce(item.isbn, '')) like lower(concat('%', :query, '%')))
        """)
    Page<LibraryCatalogueItem> search(@Param("institutionId") UUID institutionId,
                                     @Param("query") String query, Pageable pageable);

    java.util.Optional<LibraryCatalogueItem> findByIdAndInstitutionId(UUID id, UUID institutionId);
    long countByInstitutionId(UUID institutionId);
}
