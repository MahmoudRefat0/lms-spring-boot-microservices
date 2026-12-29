package com.route.lms.progress.service;

public final class ProgressCalculator {

    private ProgressCalculator() {
    }

    // Completed lessons / total lessons x 100, rounded to a whole number.
    public static int percent(long completedLessons, long totalLessons) {
        if (totalLessons == 0) {
            return 0;
        }
        return (int) Math.round(completedLessons * 100.0 / totalLessons);
    }
}
