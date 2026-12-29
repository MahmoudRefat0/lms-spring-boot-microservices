package com.route.lms.grading.service;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.math.BigDecimal;
import java.util.Arrays;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Written before the implementation (TDD).
 * isEqualTo on BigDecimal also compares the scale, so 0 and 0.00 are different here.
 */
class GradeCalculatorTest {

    // 80 on time + 90 late with a 10% penalty + one missing submission = 161 of 300.
    @Test
    void lateSubmissionWithPenaltyAndMissingSubmission() {
        BigDecimal lateScore = GradeCalculator.applyPenalty(new BigDecimal("90"), 10);

        BigDecimal grade = GradeCalculator.finalGrade(
                List.of(new BigDecimal("80"), lateScore), List.of(100, 100, 100));

        assertThat(grade).isEqualTo(new BigDecimal("53.67"));
    }

    @Test
    void noSubmissionsGiveZero() {
        assertThat(GradeCalculator.finalGrade(List.of(), List.of(100, 50))).isEqualTo(new BigDecimal("0.00"));
    }

    @Test
    void submissionWithoutGradeCountsAsZero() {
        List<BigDecimal> scores = Arrays.asList(new BigDecimal("50"), null);

        assertThat(GradeCalculator.finalGrade(scores, List.of(50, 50))).isEqualTo(new BigDecimal("50.00"));
    }

    @Test
    void cohortWithoutAssignmentsGivesZero() {
        assertThat(GradeCalculator.finalGrade(List.of(), List.of())).isEqualTo(new BigDecimal("0.00"));
    }

    @Test
    void fullScoresGiveOneHundred() {
        assertThat(GradeCalculator.finalGrade(
                List.of(new BigDecimal("20"), new BigDecimal("100")), List.of(20, 100)))
                .isEqualTo(new BigDecimal("100.00"));
    }

    // 70 of 120. The average of 100% and 50% would be 75, which is wrong.
    @Test
    void assignmentsWithDifferentMaxScoresAreNotAveraged() {
        assertThat(GradeCalculator.finalGrade(
                List.of(new BigDecimal("20"), new BigDecimal("50")), List.of(20, 100)))
                .isEqualTo(new BigDecimal("58.33"));
    }

    // 1 of 32 is exactly 3.125.
    @Test
    void finalGradeRoundsHalfUp() {
        assertThat(GradeCalculator.finalGrade(List.of(BigDecimal.ONE), List.of(32)))
                .isEqualTo(new BigDecimal("3.13"));
    }

    // 10.05 with a 10% penalty is exactly 9.045.
    @ParameterizedTest
    @CsvSource({"90, 10, 81.00", "90, 0, 90.00", "80, 50, 40.00", "10.05, 10, 9.05", "0, 20, 0.00"})
    void penaltyReducesTheScoreAndRoundsHalfUp(BigDecimal score, int penaltyPercent, BigDecimal expected) {
        assertThat(GradeCalculator.applyPenalty(score, penaltyPercent)).isEqualTo(expected);
    }
}
