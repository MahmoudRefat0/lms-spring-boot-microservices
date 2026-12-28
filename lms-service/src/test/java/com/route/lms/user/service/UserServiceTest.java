package com.route.lms.user.service;

import com.route.lms.auth.dto.RegisterRequest;
import com.route.lms.common.error.ApiException;
import com.route.lms.user.dto.UserResponse;
import com.route.lms.user.entity.Role;
import com.route.lms.user.entity.User;
import com.route.lms.user.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class UserServiceTest {

    private static final RegisterRequest REQUEST =
            new RegisterRequest("Ahmed Ali", "Ahmed@Example.com", "secret123", "01012345678");

    @Mock
    private UserRepository userRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @InjectMocks
    private UserService userService;

    @Test
    void savesHashedPasswordAndLowerCaseEmail() {
        when(userRepository.existsByEmail("ahmed@example.com")).thenReturn(false);
        when(passwordEncoder.encode("secret123")).thenReturn("hashed");
        when(userRepository.save(any(User.class))).thenAnswer(call -> call.getArgument(0));

        UserResponse response = userService.createUser(REQUEST, Role.STUDENT);

        ArgumentCaptor<User> saved = ArgumentCaptor.forClass(User.class);
        verify(userRepository).save(saved.capture());
        assertThat(saved.getValue().getPassword()).isEqualTo("hashed");
        assertThat(response.email()).isEqualTo("ahmed@example.com");
        assertThat(response.role()).isEqualTo(Role.STUDENT);
    }

    @Test
    void rejectsEmailThatAlreadyExists() {
        when(userRepository.existsByEmail("ahmed@example.com")).thenReturn(true);

        assertThatThrownBy(() -> userService.createUser(REQUEST, Role.STUDENT))
                .isInstanceOfSatisfying(ApiException.class, ex -> {
                    assertThat(ex.getStatus()).isEqualTo(HttpStatus.CONFLICT);
                    assertThat(ex.getCode()).isEqualTo("EMAIL_ALREADY_EXISTS");
                });
        verify(userRepository, never()).save(any());
    }
}
