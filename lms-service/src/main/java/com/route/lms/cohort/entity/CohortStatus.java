package com.route.lms.cohort.entity;

public enum CohortStatus {
    OPEN,
    IN_PROGRESS,
    COMPLETED,
    CANCELLED;

    // COMPLETED is missing on purpose: a cohort reaches it only when it is closed with its grades.
    public boolean canChangeTo(CohortStatus next) {
        return switch (this) {
            case OPEN -> next == IN_PROGRESS || next == CANCELLED;
            case IN_PROGRESS -> next == CANCELLED;
            case COMPLETED, CANCELLED -> false;
        };
    }
}
