package com.webintentos.auth;

public record UserProfileResponse(

    Long userId,
    String fullName,
    String email,
    String role,
    boolean enabled

) {}
