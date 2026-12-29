package com.route.lms.assignment.policy;

import com.route.lms.assignment.entity.Assignment;

import java.math.BigDecimal;

/**
 * Strategy pattern: one class for each way of handling a late submission.
 */
public interface LatePolicyStrategy {

    // Throws when the policy does not accept late submissions.
    void checkLateSubmission(Assignment assignment);

    // The final score of a late submission.
    BigDecimal finalScore(BigDecimal score, Assignment assignment);
}
