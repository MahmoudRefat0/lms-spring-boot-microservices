package com.route.lms.security;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.time.Duration;

// Values of app.jwt.* in application.yml.
@ConfigurationProperties("app.jwt")
public record JwtProperties(String secret, Duration accessTokenTtl, Duration refreshTokenTtl) {
}
