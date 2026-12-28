package com.route.lms.user.dto;

import com.route.lms.user.entity.Role;
import com.route.lms.user.entity.User;

import java.time.Instant;

// The password is never part of a response.
public record UserResponse(
        Long id,
        String fullName,
        String email,
        String phone,
        Role role,
        Instant createdAt) {

    public static UserResponse from(User user) {
        return new UserResponse(user.getId(), user.getFullName(), user.getEmail(),
                user.getPhone(), user.getRole(), user.getCreatedAt());
    }
}
