package com.server.TIMS.examinations.repository;
import com.server.TIMS.examinations.domain.ResultCorrection;
import com.server.TIMS.examinations.domain.CorrectionStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.*;
public interface ResultCorrectionRepository extends JpaRepository<ResultCorrection,UUID>{
 Optional<ResultCorrection> findByIdAndInstitutionId(UUID id,UUID institutionId);
 List<ResultCorrection> findAllByInstitutionIdAndStatus(UUID institutionId,CorrectionStatus status);
}
