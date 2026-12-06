package com.webintentos.controller;

import jakarta.validation.Valid;

import org.springframework.web.bind.annotation.*;
import org.springframework.security.core.Authentication;

import com.webintentos.auth.LoginRequest;
import com.webintentos.auth.LoginResponse;
import com.webintentos.auth.UserProfileResponse;
import com.webintentos.service.AuthService;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/login")
    public LoginResponse login(
            @Valid @RequestBody LoginRequest request) {

        return authService.login(request);
    }

    @GetMapping("/me")
    public UserProfileResponse getProfile(
            Authentication authentication) {

        return authService.getProfile(
            authentication.getName()
        );
    }
}
