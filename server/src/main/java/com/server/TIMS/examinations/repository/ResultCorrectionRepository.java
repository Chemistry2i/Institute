package com.server.TIMS.examinations.repository;
import com.server.TIMS.examinations.domain.ResultCorrection;
import com.server.TIMS.examinations.domain.CorrectionStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.*;
public interface ResultCorrectionRepository extends JpaRepository<ResultCorrection,UUID>{
 interface StatusCount { CorrectionStatus getStatus(); long getCount(); }
 @Query("select correction.status as status, count(correction) as count from ResultCorrection correction where correction.institutionId = :institutionId group by correction.status")
 List<StatusCount> dashboardCounts(@Param("institutionId") UUID institutionId);
 Optional<ResultCorrection> findByIdAndInstitutionId(UUID id,UUID institutionId);
 List<ResultCorrection> findAllByInstitutionIdAndStatus(UUID institutionId,CorrectionStatus status);
 List<ResultCorrection> findAllByInstitutionId(UUID institutionId);
}
