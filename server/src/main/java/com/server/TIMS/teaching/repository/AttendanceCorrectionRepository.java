package com.server.TIMS.teaching.repository;
import com.server.TIMS.teaching.domain.AttendanceCorrection; import com.server.TIMS.teaching.domain.CorrectionStatus;
import org.springframework.data.jpa.repository.JpaRepository; import java.util.*;
public interface AttendanceCorrectionRepository extends JpaRepository<AttendanceCorrection,UUID>{Optional<AttendanceCorrection> findByIdAndInstitutionId(UUID id,UUID institutionId); List<AttendanceCorrection> findAllByInstitutionIdAndStatus(UUID institutionId,CorrectionStatus status); List<AttendanceCorrection> findAllByInstitutionId(UUID institutionId);}
