package com.server.TIMS.finance.repository;
import com.server.TIMS.finance.domain.FeeSchedule; import org.springframework.data.jpa.repository.JpaRepository; import java.util.*;
public interface FeeScheduleRepository extends JpaRepository<FeeSchedule,UUID>{boolean existsByInstitutionIdAndCodeIgnoreCase(UUID institutionId,String code); Optional<FeeSchedule> findByIdAndInstitutionId(UUID id,UUID institutionId); List<FeeSchedule> findAllByInstitutionId(UUID institutionId);}
