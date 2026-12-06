package com.webintentos.service;

import java.nio.charset.StandardCharsets;

import org.springframework.stereotype.Service;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.AuthenticationException;

import com.webintentos.auth.LoginRequest;
import com.webintentos.auth.LoginResponse;
import com.webintentos.auth.UserProfileResponse;
import com.webintentos.entity.User;
import com.webintentos.repository.UserRepository;
import com.webintentos.security.JwtTokenService;

@Service
public class AuthService {

    private final AuthenticationManager authenticationManager;
    private final UserRepository userRepository;
    private final JwtTokenService jwtTokenService;
    private final AuditService auditService;

    public AuthService(
            AuthenticationManager authenticationManager,
            UserRepository userRepository,
            JwtTokenService jwtTokenService,
            AuditService auditService) {

        this.authenticationManager = authenticationManager;
        this.userRepository = userRepository;
        this.jwtTokenService = jwtTokenService;
        this.auditService = auditService;
    }

    public LoginResponse login(LoginRequest request) {

        String email = request.email().trim();

        if (request.password()
                .getBytes(StandardCharsets.UTF_8).length > 72) {

            throw new ResponseStatusException(
                HttpStatus.UNAUTHORIZED,
                "Invalid email or password"
            );
        }

        Authentication authentication;

        try {
            authentication = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(
                    email,
                    request.password()
                )
            );

        } catch (AuthenticationException exception) {

            throw new ResponseStatusException(
                HttpStatus.UNAUTHORIZED,
                "Invalid email or password"
            );
        }

        User user = findEnabledUser(
            authentication.getName()
        );

        String token = jwtTokenService.generateToken(user);

        auditService.recordIndependent(
                user.getId(),
                user.getRole().name(),
                "LOGIN_SUCCESS",
                "SUCCESS",
                "User authenticated successfully."
        );

        return new LoginResponse(
            token,
            "Bearer",
            1800,
            user.getId(),
            user.getFullName(),
            user.getEmail(),
            user.getRole().name()
        );
    }

    public UserProfileResponse getProfile(String email) {

        User user = findEnabledUser(email);

        return new UserProfileResponse(
            user.getId(),
            user.getFullName(),
            user.getEmail(),
            user.getRole().name(),
            user.isEnabled()
        );
    }

    private User findEnabledUser(String email) {

        return userRepository
            .findByEmailIgnoreCase(email)
            .filter(User::isEnabled)
            .orElseThrow(() ->
                new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "Account unavailable"
                )
            );
    }
}
