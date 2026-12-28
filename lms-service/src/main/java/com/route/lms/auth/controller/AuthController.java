package com.route.lms.auth.controller;

import com.route.lms.auth.dto.LoginRequest;
import com.route.lms.auth.dto.LoginResponse;
import com.route.lms.auth.dto.RefreshRequest;
import com.route.lms.auth.dto.RefreshResponse;
import com.route.lms.auth.dto.RegisterRequest;
import com.route.lms.auth.service.AuthService;
import com.route.lms.security.UserPrincipal;
import com.route.lms.user.dto.UserResponse;
import com.route.lms.user.entity.Role;
import com.route.lms.user.service.UserService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/auth")
@RequiredArgsConstructor
public class AuthController {

    private final UserService userService;
    private final AuthService authService;

    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    public UserResponse register(@Valid @RequestBody RegisterRequest request) {
        return userService.createUser(request, Role.STUDENT);
    }

    @PostMapping("/login")
    public LoginResponse login(@Valid @RequestBody LoginRequest request) {
        return authService.login(request);
    }

    @PostMapping("/refresh")
    public RefreshResponse refresh(@Valid @RequestBody RefreshRequest request) {
        return authService.refresh(request.refreshToken());
    }

    @PostMapping("/logout")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void logout(@AuthenticationPrincipal UserPrincipal user) {
        authService.logout(user.getId());
    }
}
