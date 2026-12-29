package com.route.lms.grading.service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Collection;
import java.util.Objects;

/**
 * Grade arithmetic. Every result has 2 decimal places and is rounded HALF_UP.
 */
public final class GradeCalculator {

    private static final BigDecimal ONE_HUNDRED = BigDecimal.valueOf(100);
    private static final int SCALE = 2;

    private GradeCalculator() {
    }

    // 90 with a 10% penalty is 90 x (100 - 10) / 100 = 81.00.
    public static BigDecimal applyPenalty(BigDecimal score, int penaltyPercent) {
        return score.multiply(ONE_HUNDRED.subtract(BigDecimal.valueOf(penaltyPercent)))
                .divide(ONE_HUNDRED, SCALE, RoundingMode.HALF_UP);
    }

    /**
     * Sum of the student's final scores / sum of the max scores of all the cohort's assignments x 100.
     * A missing submission is simply not in finalScores, so it adds 0. A null score is not graded yet.
     */
    public static BigDecimal finalGrade(Collection<BigDecimal> finalScores, Collection<Integer> maxScores) {
        BigDecimal totalMax = maxScores.stream()
                .map(BigDecimal::valueOf)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        if (totalMax.signum() == 0) {
            return BigDecimal.ZERO.setScale(SCALE);
        }
        BigDecimal totalScore = finalScores.stream()
                .filter(Objects::nonNull)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        // Multiply before dividing, so the result is rounded only once.
        return totalScore.multiply(ONE_HUNDRED).divide(totalMax, SCALE, RoundingMode.HALF_UP);
    }
}
