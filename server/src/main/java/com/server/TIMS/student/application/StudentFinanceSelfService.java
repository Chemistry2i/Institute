package com.server.TIMS.student.application;

import com.server.TIMS.finance.api.FinanceDtos;
import com.server.TIMS.finance.application.FinanceService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class StudentFinanceSelfService {
    private final CurrentStudentProvider currentStudent;
    private final FinanceService finance;

    public StudentFinanceSelfService(CurrentStudentProvider currentStudent, FinanceService finance) {
        this.currentStudent = currentStudent;
        this.finance = finance;
    }

    @Transactional(readOnly = true)
    public FinanceDtos.AccountStatement myStatement(String currency) {
        if (currency == null || !currency.matches("[A-Z]{3}")) {
            throw new IllegalArgumentException("Currency must be a three-letter uppercase code");
        }
        return finance.statement(currentStudent.currentStudent().getId(), currency);
    }

    @Transactional(readOnly = true)
    public List<FinanceDtos.PaymentResponse> myReceipts() {
        return finance.payments(currentStudent.currentStudent().getId());
    }
}
