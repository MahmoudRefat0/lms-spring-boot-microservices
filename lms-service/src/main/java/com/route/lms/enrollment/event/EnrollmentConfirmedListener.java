package com.route.lms.enrollment.event;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionalEventListener;

/**
 * Observer pattern: the enrollment service publishes the event and does not know this class.
 * Runs after the commit, so nobody is welcomed when the enrollment is rolled back.
 */
@Slf4j
@Component
public class EnrollmentConfirmedListener {

    @TransactionalEventListener
    public void welcome(EnrollmentConfirmed event) {
        log.info("Welcome {}! Your seat in \"{}\" is confirmed (enrollment {})",
                event.studentName(), event.cohortName(), event.enrollmentId());
    }
}
