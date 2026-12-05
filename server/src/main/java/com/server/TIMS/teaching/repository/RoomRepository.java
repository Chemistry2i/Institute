package com.server.TIMS.teaching.repository;
import com.server.TIMS.teaching.domain.Room; import org.springframework.data.jpa.repository.JpaRepository;
import java.util.*;
public interface RoomRepository extends JpaRepository<Room,UUID>{boolean existsByInstitutionIdAndCodeIgnoreCase(UUID institutionId,String code); Optional<Room> findByIdAndInstitutionId(UUID id,UUID institutionId); List<Room> findAllByInstitutionId(UUID institutionId); List<Room> findAllByInstitutionIdAndActiveTrue(UUID institutionId);}
