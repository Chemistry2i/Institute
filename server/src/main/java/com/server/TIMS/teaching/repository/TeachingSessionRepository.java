package com.server.TIMS.teaching.repository;
import com.server.TIMS.teaching.domain.TeachingSession; import org.springframework.data.jpa.repository.JpaRepository;
import java.time.*; import java.util.*;
public interface TeachingSessionRepository extends JpaRepository<TeachingSession,UUID>{Optional<TeachingSession> findByIdAndInstitutionId(UUID id,UUID institutionId); List<TeachingSession> findAllByInstitutionIdAndSessionDate(UUID institutionId,LocalDate date); List<TeachingSession> findAllByInstitutionId(UUID institutionId);}
