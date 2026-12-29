package com.route.lms.assignment.policy;

import com.route.lms.assignment.entity.LatePolicy;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Component;

import java.util.Map;

/**
 * Factory pattern: picks the strategy for an enum value.
 * Both beans have the same type, so @Qualifier tells Spring which one goes where.
 */
@Component
public class LatePolicyFactory {

    private final Map<LatePolicy, LatePolicyStrategy> strategies;

    public LatePolicyFactory(@Qualifier("rejectLate") LatePolicyStrategy rejectLate,
                             @Qualifier("fixedPenalty") LatePolicyStrategy fixedPenalty) {
        this.strategies = Map.of(
                LatePolicy.REJECT_LATE, rejectLate,
                LatePolicy.FIXED_PENALTY, fixedPenalty);
    }

    public LatePolicyStrategy get(LatePolicy policy) {
        return strategies.get(policy);
    }
}
