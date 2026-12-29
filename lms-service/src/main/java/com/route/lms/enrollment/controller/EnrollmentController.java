package com.route.lms.enrollment.controller;

import com.route.lms.common.dto.PageQuery;
import com.route.lms.common.dto.PageResponse;
import com.route.lms.enrollment.dto.EnrollmentResponse;
import com.route.lms.enrollment.dto.MyEnrollmentResponse;
import com.route.lms.enrollment.dto.RosterEntry;
import com.route.lms.enrollment.service.EnrollmentService;
import com.route.lms.security.UserPrincipal;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
public class EnrollmentController {

    private final EnrollmentService enrollmentService;

    @PostMapping("/cohorts/{id}/enrollments")
    @PreAuthorize("hasRole('STUDENT')")
    @ResponseStatus(HttpStatus.CREATED)
    public EnrollmentResponse enroll(@PathVariable Long id, @AuthenticationPrincipal UserPrincipal user) {
        return enrollmentService.enroll(id, user.getId());
    }

    @DeleteMapping("/enrollments/{id}")
    @PreAuthorize("hasRole('STUDENT')")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void withdraw(@PathVariable Long id, @AuthenticationPrincipal UserPrincipal user) {
        enrollmentService.withdraw(id, user.getId());
    }

    @GetMapping("/enrollments/me")
    @PreAuthorize("hasRole('STUDENT')")
    public List<MyEnrollmentResponse> findMine(@AuthenticationPrincipal UserPrincipal user) {
        return enrollmentService.findMine(user.getId());
    }

    @GetMapping("/admin/cohorts/{id}/enrollments")
    @PreAuthorize("hasAnyRole('INSTRUCTOR', 'ADMIN')")
    public PageResponse<RosterEntry> roster(@PathVariable Long id,
                                            @Valid @ParameterObject PageQuery query,
                                            @AuthenticationPrincipal UserPrincipal user) {
        return enrollmentService.roster(id, query, user);
    }
}
