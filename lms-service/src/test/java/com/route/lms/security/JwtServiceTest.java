package com.route.lms.security;

import com.route.lms.user.entity.Role;
import org.junit.jupiter.api.Test;

import java.time.Duration;

import static org.assertj.core.api.Assertions.assertThat;

class JwtServiceTest {

    private static final String SECRET = "first-test-secret-that-is-long-enough-1234";
    private static final String OTHER_SECRET = "other-test-secret-that-is-long-enough-1234";
    private static final UserPrincipal USER = new UserPrincipal(7L, "ahmed@example.com", null, Role.STUDENT);

    @Test
    void readsBackTheUserFromTheToken() {
        JwtService service = service(SECRET, Duration.ofMinutes(15));

        UserPrincipal parsed = service.parse(service.createAccessToken(USER)).orElseThrow();

        assertThat(parsed.getId()).isEqualTo(7L);
        assertThat(parsed.getEmail()).isEqualTo("ahmed@example.com");
        assertThat(parsed.getRole()).isEqualTo(Role.STUDENT);
    }

    @Test
    void rejectsExpiredToken() {
        JwtService service = service(SECRET, Duration.ofMinutes(-1));

        assertThat(service.parse(service.createAccessToken(USER))).isEmpty();
    }

    @Test
    void rejectsTokenSignedWithAnotherSecret() {
        String foreignToken = service(OTHER_SECRET, Duration.ofMinutes(15)).createAccessToken(USER);

        assertThat(service(SECRET, Duration.ofMinutes(15)).parse(foreignToken)).isEmpty();
    }

    @Test
    void rejectsTextThatIsNotAToken() {
        assertThat(service(SECRET, Duration.ofMinutes(15)).parse("not-a-token")).isEmpty();
    }

    private JwtService service(String secret, Duration ttl) {
        return new JwtService(new JwtProperties(secret, ttl, Duration.ofDays(7)));
    }
}
