package com.route.lms.config;

import com.route.lms.auth.dto.RegisterRequest;
import com.route.lms.user.entity.Role;
import com.route.lms.user.repository.UserRepository;
import com.route.lms.user.service.UserService;
import jakarta.validation.Validation;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class FirstAdminInitializerTest {

    private static final String EMAIL = "admin@example.com";
    private static final String PASSWORD = "secret123";

    private final UserRepository userRepository = mock(UserRepository.class);
    private final UserService userService = mock(UserService.class);

    @Test
    void createsTheAdminOnAnEmptyDatabase() {
        initializer(EMAIL, PASSWORD).run(null);

        verify(userService).createUser(new RegisterRequest("Route Admin", EMAIL, PASSWORD, null), Role.ADMIN);
    }

    @Test
    void doesNothingWhenAnAdminExistsOrNoEmailIsSet() {
        initializer("", "").run(null);
        when(userRepository.existsByRole(Role.ADMIN)).thenReturn(true);
        initializer(EMAIL, PASSWORD).run(null);

        verifyNoInteractions(userService);
    }

    @Test
    void refusesAWeakPassword() {
        assertThatThrownBy(() -> initializer(EMAIL, "123").run(null)).isInstanceOf(IllegalStateException.class);

        verifyNoInteractions(userService);
    }

    private FirstAdminInitializer initializer(String email, String password) {
        return new FirstAdminInitializer(userRepository, userService,
                Validation.buildDefaultValidatorFactory().getValidator(), email, password);
    }
}
