package com.route.lms.assignment.policy;

import com.route.lms.assignment.entity.Assignment;
import com.route.lms.common.error.ApiException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;

@Component("rejectLate")
public class RejectLateStrategy implements LatePolicyStrategy {

    @Override
    public void checkLateSubmission(Assignment assignment) {
        throw new ApiException(HttpStatus.UNPROCESSABLE_ENTITY, "DEADLINE_PASSED",
                "The deadline has passed and late submissions are not accepted");
    }

    // Never used in practice, because a late submission is rejected before it is saved.
    @Override
    public BigDecimal finalScore(BigDecimal score, Assignment assignment) {
        return score;
    }
}
