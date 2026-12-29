package com.route.lms.assignment.policy;

import com.route.lms.assignment.entity.Assignment;
import com.route.lms.assignment.entity.LatePolicy;
import com.route.lms.common.error.ApiException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.springframework.http.HttpStatus;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class LatePolicyFactoryTest {

    private final LatePolicyFactory factory =
            new LatePolicyFactory(new RejectLateStrategy(), new FixedPenaltyStrategy());

    // Fails when somebody adds a policy to the enum and forgets the factory.
    @ParameterizedTest
    @EnumSource(LatePolicy.class)
    void everyPolicyHasAStrategy(LatePolicy policy) {
        assertThat(factory.get(policy)).isNotNull();
    }

    @Test
    void rejectLateRefusesTheSubmission() {
        assertThatThrownBy(() -> factory.get(LatePolicy.REJECT_LATE).checkLateSubmission(new Assignment()))
                .isInstanceOfSatisfying(ApiException.class, ex -> {
                    assertThat(ex.getStatus()).isEqualTo(HttpStatus.UNPROCESSABLE_ENTITY);
                    assertThat(ex.getCode()).isEqualTo("DEADLINE_PASSED");
                });
    }

    @Test
    void fixedPenaltyAcceptsTheSubmissionAndReducesTheScore() {
        Assignment assignment = new Assignment();
        assignment.setPenaltyPercent(10);
        LatePolicyStrategy strategy = factory.get(LatePolicy.FIXED_PENALTY);

        strategy.checkLateSubmission(assignment);

        assertThat(strategy.finalScore(new BigDecimal("90"), assignment)).isEqualTo(new BigDecimal("81.00"));
    }
}
