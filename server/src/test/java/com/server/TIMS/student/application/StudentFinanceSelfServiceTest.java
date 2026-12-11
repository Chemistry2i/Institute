package com.server.TIMS.student.application;

import com.server.TIMS.finance.api.FinanceDtos;
import com.server.TIMS.finance.application.FinanceService;
import com.server.TIMS.finance.application.StudentInvoicePaymentService;
import com.server.TIMS.student.domain.Student;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class StudentFinanceSelfServiceTest {
    private final CurrentStudentProvider currentStudent = mock(CurrentStudentProvider.class);
    private final FinanceService finance = mock(FinanceService.class);
    private final StudentInvoicePaymentService invoicePayments = mock(StudentInvoicePaymentService.class);
    private final StudentFinanceSelfService selfService =
        new StudentFinanceSelfService(currentStudent, finance, invoicePayments);

    @Test
    void readsStatementForTheLinkedStudentAndRequestedCurrency() {
        UUID studentId = UUID.randomUUID();
        Student student = mock(Student.class);
        when(currentStudent.currentStudent()).thenReturn(student);
        when(student.getId()).thenReturn(studentId);
        FinanceDtos.AccountStatement statement =
            new FinanceDtos.AccountStatement(studentId, "USD", BigDecimal.ZERO, List.of());
        when(finance.statement(studentId, "USD")).thenReturn(statement);

        assertThat(selfService.myStatement("USD")).isSameAs(statement);
        verify(finance).statement(studentId, "USD");
    }

    @Test
    void rejectsMalformedCurrencyCodes() {
        assertThatThrownBy(() -> selfService.myStatement("usd"))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessage("Currency must be a three-letter uppercase code");
        verifyNoInteractions(currentStudent, finance);
    }

    @Test
    void readsReceiptsForTheLinkedStudent() {
        UUID studentId = UUID.randomUUID();
        Student student = mock(Student.class);
        when(currentStudent.currentStudent()).thenReturn(student);
        when(student.getId()).thenReturn(studentId);
        List<FinanceDtos.PaymentResponse> receipts = List.of();
        when(finance.payments(studentId)).thenReturn(receipts);

        assertThat(selfService.myReceipts()).isSameAs(receipts);
        verify(finance).payments(studentId);
    }
}
