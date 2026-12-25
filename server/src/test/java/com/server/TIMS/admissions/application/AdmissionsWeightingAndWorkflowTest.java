package com.server.TIMS.admissions.application;

import org.junit.jupiter.api.Test;

import java.lang.reflect.Method;
import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;

class AdmissionsWeightingAndWorkflowTest {

    private BigDecimal invokeGradePoints(String grade) throws Exception {
        Method method = AdmissionsService.class.getDeclaredMethod("gradePoints", String.class);
        method.setAccessible(true);
        // gradePoints is pure and does not touch any instance fields
        AdmissionsService service = allocateWithoutConstructor();
        return (BigDecimal) method.invoke(service, grade);
    }

    private BigDecimal invokeOLevelWeight(String grade) throws Exception {
        Method method = AdmissionsService.class.getDeclaredMethod("oLevelWeightForGrade", String.class);
        method.setAccessible(true);
        AdmissionsService service = allocateWithoutConstructor();
        return (BigDecimal) method.invoke(service, grade);
    }

    private AdmissionsService allocateWithoutConstructor() throws Exception {
        var unsafeField = sun.misc.Unsafe.class.getDeclaredField("theUnsafe");
        unsafeField.setAccessible(true);
        sun.misc.Unsafe unsafe = (sun.misc.Unsafe) unsafeField.get(null);
        return (AdmissionsService) unsafe.allocateInstance(AdmissionsService.class);
    }

    @Test
    void uaceGradePointsMatchStandardScale() throws Exception {
        assertThat(invokeGradePoints("A")).isEqualByComparingTo("6");
        assertThat(invokeGradePoints("B")).isEqualByComparingTo("5");
        assertThat(invokeGradePoints("C")).isEqualByComparingTo("4");
        assertThat(invokeGradePoints("D")).isEqualByComparingTo("3");
        assertThat(invokeGradePoints("E")).isEqualByComparingTo("2");
        assertThat(invokeGradePoints("O")).isEqualByComparingTo("1");
        assertThat(invokeGradePoints("F")).isEqualByComparingTo("0");
    }

    @Test
    void oLevelWeightsMatchUgandaUceScale() throws Exception {
        assertThat(invokeOLevelWeight("D1")).isEqualByComparingTo("0.3");
        assertThat(invokeOLevelWeight("D2")).isEqualByComparingTo("0.3");
        assertThat(invokeOLevelWeight("C3")).isEqualByComparingTo("0.2");
        assertThat(invokeOLevelWeight("C6")).isEqualByComparingTo("0.2");
        assertThat(invokeOLevelWeight("P7")).isEqualByComparingTo("0.1");
        assertThat(invokeOLevelWeight("P8")).isEqualByComparingTo("0.1");
        assertThat(invokeOLevelWeight("F9")).isEqualByComparingTo("0.0");
    }

    @Test
    void combinedWeightFollowsEssentialRelevantDesirableRules() throws Exception {
        // Two essential subjects (A=6 x3=18, B=5 x3=15), third-best essential (C=4 x2=8)
        BigDecimal e1 = invokeGradePoints("A").multiply(new BigDecimal("3"));
        BigDecimal e2 = invokeGradePoints("B").multiply(new BigDecimal("3"));
        BigDecimal e3 = invokeGradePoints("C").multiply(new BigDecimal("2"));
        BigDecimal aLevelTotal = e1.add(e2).add(e3);
        assertThat(aLevelTotal).isEqualByComparingTo("41");

        // O-Level: 5 distinctions (0.3) + 3 credits (0.2) = 1.5 + 0.6 = 2.1
        BigDecimal oLevelTotal = invokeOLevelWeight("D1").multiply(new BigDecimal("5"))
            .add(invokeOLevelWeight("C4").multiply(new BigDecimal("3")));
        assertThat(oLevelTotal).isEqualByComparingTo("2.1");

        // Combined weight before scheme adjustment = 43.1
        assertThat(aLevelTotal.add(oLevelTotal)).isEqualByComparingTo("43.1");
    }
}
