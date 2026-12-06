package com.webintentos.security;

import org.springframework.stereotype.Service;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;

import com.webintentos.auth.Role;
import com.webintentos.entity.User;
import com.webintentos.repository.UserRepository;

@Service
public class CurrentUserService {

    private final UserRepository userRepository;

    public CurrentUserService(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    public User getCurrentUser() {

        Authentication authentication =
            SecurityContextHolder.getContext().getAuthentication();

        if (!(authentication instanceof JwtAuthenticationToken jwt)
                || !authentication.isAuthenticated()) {

            throw new ResponseStatusException(
                HttpStatus.UNAUTHORIZED,
                "Authentication required"
            );
        }

        User user = userRepository
            .findByEmailIgnoreCase(jwt.getName())
            .filter(User::isEnabled)
            .orElseThrow(() ->
                new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "Account unavailable"
                )
            );

        String tokenRole = jwt.getToken()
            .getClaimAsString("role");

        Object tokenUserId = jwt.getToken()
            .getClaims().get("userId");

        if (!(tokenUserId instanceof Number id)
                || id.longValue() != user.getId().longValue()
                || !user.getRole().name().equals(tokenRole)) {

            throw new ResponseStatusException(
                HttpStatus.UNAUTHORIZED,
                "Account details changed. Please log in again."
            );
        }

        return user;
    }

    public Long getCurrentUserId() {
        return getCurrentUser().getId();
    }

    public Role getCurrentRole() {
        return getCurrentUser().getRole();
    }

    public boolean isAdmin() {
        return getCurrentRole() == Role.ADMIN;
    }

    public void validateWorkflowAccess(Long ownerUserId) {

        User currentUser = getCurrentUser();

        if (currentUser.getRole() == Role.ADMIN) {
            return;
        }

        if (ownerUserId == null
                || !ownerUserId.equals(currentUser.getId())) {

            throw new ResponseStatusException(
                HttpStatus.FORBIDDEN,
                "You do not have access to this workflow"
            );
        }
    }
}
