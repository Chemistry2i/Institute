package com.server.TIMS.finance.repository;
import com.server.TIMS.finance.domain.FeeScheduleItem; import org.springframework.data.jpa.repository.JpaRepository; import java.util.*;
public interface FeeScheduleItemRepository extends JpaRepository<FeeScheduleItem,UUID>{
    List<FeeScheduleItem> findAllByInstitutionIdAndFeeScheduleId(UUID institutionId,UUID scheduleId);
    List<FeeScheduleItem> findAllByInstitutionIdAndFeeScheduleIdIn(UUID institutionId,Collection<UUID> scheduleIds);
}
