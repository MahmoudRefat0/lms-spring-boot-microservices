package com.route.lms.submission.controller;

import com.route.lms.security.UserPrincipal;
import com.route.lms.submission.dto.GradeRequest;
import com.route.lms.submission.dto.SubmissionRequest;
import com.route.lms.submission.dto.SubmissionResponse;
import com.route.lms.submission.service.SubmissionService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
public class SubmissionController {

    private final SubmissionService submissionService;

    @PostMapping("/assignments/{id}/submissions")
    @PreAuthorize("hasRole('STUDENT')")
    @ResponseStatus(HttpStatus.CREATED)
    public SubmissionResponse submit(@PathVariable Long id,
                                     @Valid @RequestBody SubmissionRequest request,
                                     @AuthenticationPrincipal UserPrincipal user) {
        return submissionService.submit(id, request, user.getId());
    }

    @PutMapping("/submissions/{id}/grade")
    @PreAuthorize("hasAnyRole('INSTRUCTOR', 'ADMIN')")
    public SubmissionResponse grade(@PathVariable Long id,
                                    @Valid @RequestBody GradeRequest request,
                                    @AuthenticationPrincipal UserPrincipal user) {
        return submissionService.grade(id, request, user);
    }

    @GetMapping("/submissions/{id}")
    public SubmissionResponse get(@PathVariable Long id, @AuthenticationPrincipal UserPrincipal user) {
        return submissionService.get(id, user);
    }
}
