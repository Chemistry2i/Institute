package com.server.TIMS.finance.repository;

import com.server.TIMS.finance.domain.StudentAccount;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface StudentAccountRepository extends JpaRepository<StudentAccount, UUID> {
    Optional<StudentAccount> findByInstitutionIdAndStudentId(UUID institutionId, UUID studentId);
    List<StudentAccount> findAllByInstitutionIdOrderByStudentIdAsc(UUID institutionId);
    Optional<StudentAccount> findByInstitutionIdAndAccountNumber(UUID institutionId, String accountNumber);
}