package com.webintentos.data;

import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;
import org.springframework.security.crypto.password.PasswordEncoder;

import com.webintentos.auth.Role;
import com.webintentos.entity.User;
import com.webintentos.repository.UserRepository;

@Component
public class UserDataInitializer implements CommandLineRunner {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    public UserDataInitializer(
            UserRepository userRepository,
            PasswordEncoder passwordEncoder) {

        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    public void run(String... args) {

        createUser(
            "Demo Employee",
            "employee@webintentos.local",
            "WEBINTENTOS_EMPLOYEE_PASSWORD",
            Role.EMPLOYEE
        );

        createUser(
            "Demo Manager",
            "manager@webintentos.local",
            "WEBINTENTOS_MANAGER_PASSWORD",
            Role.MANAGER
        );

        createUser(
            "System Administrator",
            "admin@webintentos.local",
            "WEBINTENTOS_ADMIN_PASSWORD",
            Role.ADMIN
        );
    }

    private void createUser(
            String fullName,
            String email,
            String passwordVariable,
            Role role) {

        if (userRepository.existsByEmailIgnoreCase(email)) {
            System.out.println(
                "Account already exists: " + email
            );
            return;
        }

        String password = System.getenv(passwordVariable);

        if (password == null || password.isBlank()) {
            System.out.println(
                "Account initialization skipped: " + email
            );
            return;
        }

        if (password.length() < 12 ||
            password.getBytes(java.nio.charset.StandardCharsets.UTF_8).length > 72) {
            throw new IllegalArgumentException(
                "Invalid password length for " + email
            );
        }

        User user = new User();

        user.setFullName(fullName);
        user.setEmail(email);
        user.setPasswordHash(
            passwordEncoder.encode(password)
        );
        user.setRole(role);
        user.setEnabled(true);

        userRepository.save(user);

        System.out.println(
            "Account created: " + email + " [" + role + "]"
        );
    }
}
