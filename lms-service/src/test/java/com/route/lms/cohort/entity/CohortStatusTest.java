package com.route.lms.cohort.entity;

import org.junit.jupiter.api.Test;

import java.util.Map;
import java.util.Set;

import static com.route.lms.cohort.entity.CohortStatus.CANCELLED;
import static com.route.lms.cohort.entity.CohortStatus.COMPLETED;
import static com.route.lms.cohort.entity.CohortStatus.IN_PROGRESS;
import static com.route.lms.cohort.entity.CohortStatus.OPEN;
import static org.assertj.core.api.Assertions.assertThat;

class CohortStatusTest {

    private static final Map<CohortStatus, Set<CohortStatus>> ALLOWED = Map.of(
            OPEN, Set.of(IN_PROGRESS, CANCELLED),
            IN_PROGRESS, Set.of(CANCELLED),
            COMPLETED, Set.of(),
            CANCELLED, Set.of());

    @Test
    void allowsOnlyTheListedChanges() {
        for (CohortStatus from : CohortStatus.values()) {
            for (CohortStatus to : CohortStatus.values()) {
                assertThat(from.canChangeTo(to)).as(from + " to " + to).isEqualTo(ALLOWED.get(from).contains(to));
            }
        }
    }
}
