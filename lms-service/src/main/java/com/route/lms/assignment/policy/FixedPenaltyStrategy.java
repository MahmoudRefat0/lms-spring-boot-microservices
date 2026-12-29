package com.route.lms.assignment.policy;

import com.route.lms.assignment.entity.Assignment;
import com.route.lms.grading.service.GradeCalculator;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;

@Component("fixedPenalty")
public class FixedPenaltyStrategy implements LatePolicyStrategy {

    @Override
    public void checkLateSubmission(Assignment assignment) {
        // Late submissions are accepted. The penalty is applied when the submission is graded.
    }

    @Override
    public BigDecimal finalScore(BigDecimal score, Assignment assignment) {
        return GradeCalculator.applyPenalty(score, assignment.getPenaltyPercent());
    }
}
