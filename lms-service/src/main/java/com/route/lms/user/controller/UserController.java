package com.route.lms.user.controller;

import com.route.lms.auth.dto.RegisterRequest;
import com.route.lms.security.UserPrincipal;
import com.route.lms.user.dto.UserResponse;
import com.route.lms.user.entity.Role;
import com.route.lms.user.service.UserService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
public class UserController {

    private final UserService userService;

    @GetMapping("/users/me")
    public UserResponse me(@AuthenticationPrincipal UserPrincipal user) {
        return userService.getUser(user.getId());
    }

    @PostMapping("/admin/users")
    @PreAuthorize("hasRole('ADMIN')")
    @ResponseStatus(HttpStatus.CREATED)
    public UserResponse createInstructor(@Valid @RequestBody RegisterRequest request) {
        return userService.createUser(request, Role.INSTRUCTOR);
    }
}
