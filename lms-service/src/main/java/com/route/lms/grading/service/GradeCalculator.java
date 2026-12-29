package com.route.lms.grading.service;

import java.math.BigDecimal;
import java.util.Collection;

/**
 * Not implemented yet. The tests in GradeCalculatorTest describe the expected behaviour.
 */
public final class GradeCalculator {

    private GradeCalculator() {
    }

    public static BigDecimal applyPenalty(BigDecimal score, int penaltyPercent) {
        throw new UnsupportedOperationException("Not implemented yet");
    }

    public static BigDecimal finalGrade(Collection<BigDecimal> finalScores, Collection<Integer> maxScores) {
        throw new UnsupportedOperationException("Not implemented yet");
    }
}
