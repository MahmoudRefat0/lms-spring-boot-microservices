package com.route.lms.config;

import com.route.lms.auth.dto.RegisterRequest;
import com.route.lms.user.entity.Role;
import com.route.lms.user.repository.UserRepository;
import com.route.lms.user.service.UserService;
import jakarta.validation.Validator;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

/**
 * Creates the first admin on a new server, because nobody can register as an admin through the API.
 */
@Slf4j
@Component
public class FirstAdminInitializer implements ApplicationRunner {

    private final UserRepository userRepository;
    private final UserService userService;
    private final Validator validator;
    private final String email;
    private final String password;

    public FirstAdminInitializer(UserRepository userRepository,
                                 UserService userService,
                                 Validator validator,
                                 @Value("${app.admin.email}") String email,
                                 @Value("${app.admin.password}") String password) {
        this.userRepository = userRepository;
        this.userService = userService;
        this.validator = validator;
        this.email = email;
        this.password = password;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (!StringUtils.hasText(email) || userRepository.existsByRole(Role.ADMIN)) {
            return;
        }
        RegisterRequest admin = new RegisterRequest("Route Admin", email, password, null);
        if (!validator.validate(admin).isEmpty()) {
            throw new IllegalStateException("ADMIN_EMAIL must be an email, and ADMIN_PASSWORD needs "
                    + "at least 8 characters with a letter and a digit");
        }
        userService.createUser(admin, Role.ADMIN);
        log.info("First admin created");
    }
}
