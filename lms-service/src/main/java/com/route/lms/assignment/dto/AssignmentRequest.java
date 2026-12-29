package com.route.lms.assignment.dto;

import com.route.lms.assignment.entity.LatePolicy;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.Instant;

public record AssignmentRequest(

        @NotBlank
        @Size(max = 255)
        String title,

        @NotBlank
        String description,

        // Scores are stored as NUMBER(5,2), so 999.99 is the largest one that fits.
        @NotNull
        @Min(1)
        @Max(999)
        Integer maxScore,

        // With a time zone, for example 2027-02-10T20:00:00Z.
        @NotNull
        Instant dueAt,

        @NotNull
        LatePolicy latePolicy,

        // Required only when latePolicy is FIXED_PENALTY.
        @Min(0)
        @Max(50)
        Integer penaltyPercent) {
}
