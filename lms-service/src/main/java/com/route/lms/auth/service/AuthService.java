package com.route.lms.auth.service;

import com.route.lms.auth.dto.LoginRequest;
import com.route.lms.auth.dto.LoginResponse;
import com.route.lms.auth.dto.RefreshResponse;
import com.route.lms.common.error.ApiException;
import com.route.lms.security.JwtService;
import com.route.lms.security.UserPrincipal;
import com.route.lms.user.entity.User;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.stereotype.Service;

import java.util.Locale;

@Service
@RequiredArgsConstructor
public class AuthService {

    private final AuthenticationManager authenticationManager;
    private final JwtService jwtService;
    private final RefreshTokenService refreshTokenService;

    public LoginResponse login(LoginRequest request) {
        UserPrincipal user = authenticate(request.email().toLowerCase(Locale.ROOT), request.password());
        return new LoginResponse(jwtService.createAccessToken(user), refreshTokenService.issue(user.getId()));
    }

    public RefreshResponse refresh(String refreshToken) {
        User user = refreshTokenService.verify(refreshToken);
        return new RefreshResponse(jwtService.createAccessToken(UserPrincipal.from(user)));
    }

    public void logout(Long userId) {
        refreshTokenService.revokeAll(userId);
    }

    // Spring Security throws the same exception for an unknown email and for a wrong password.
    private UserPrincipal authenticate(String email, String password) {
        try {
            return (UserPrincipal) authenticationManager
                    .authenticate(UsernamePasswordAuthenticationToken.unauthenticated(email, password))
                    .getPrincipal();
        } catch (BadCredentialsException ex) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "INVALID_CREDENTIALS", "Wrong email or password");
        }
    }
}
