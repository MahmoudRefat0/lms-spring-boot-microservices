package com.route.lms.common.aspect;

import lombok.extern.slf4j.Slf4j;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.time.Duration;

/**
 * Logs every service method that takes too long. The services do not know about it.
 * Only the name and the duration are logged, never the arguments: they can hold passwords or tokens.
 */
@Slf4j
@Aspect
@Component
public class SlowServiceAspect {

    private final Duration threshold;

    public SlowServiceAspect(@Value("${app.slow-service-threshold}") Duration threshold) {
        this.threshold = threshold;
    }

    @Around("@within(org.springframework.stereotype.Service)")
    public Object measure(ProceedingJoinPoint method) throws Throwable {
        long start = System.nanoTime();
        try {
            return method.proceed();
        } finally {
            Duration duration = Duration.ofNanos(System.nanoTime() - start);
            if (duration.compareTo(threshold) > 0) {
                log.warn("Slow service method: {} took {} ms",
                        method.getSignature().toShortString(), duration.toMillis());
            }
        }
    }
}
