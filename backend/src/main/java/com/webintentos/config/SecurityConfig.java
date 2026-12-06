package com.webintentos.config;

import java.util.List;

import jakarta.servlet.DispatcherType;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.ProviderManager;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;

import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;

import org.springframework.security.crypto.password.PasswordEncoder;

import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.oauth2.server.resource.authentication.JwtGrantedAuthoritiesConverter;

import org.springframework.security.web.SecurityFilterChain;

import com.webintentos.security.CustomUserDetailsService;
import com.webintentos.security.SecurityAuditFilter;
import com.webintentos.service.AuditService;
import org.springframework.security.web.context.SecurityContextHolderFilter;

@Configuration
@EnableWebSecurity
@EnableMethodSecurity
public class SecurityConfig {

    @Bean
    public AuthenticationManager authenticationManager(
            CustomUserDetailsService userDetailsService,
            PasswordEncoder passwordEncoder) {

        DaoAuthenticationProvider provider =
            new DaoAuthenticationProvider(userDetailsService);

        provider.setPasswordEncoder(passwordEncoder);

        return new ProviderManager(List.of(provider));
    }

    @Bean
    public JwtAuthenticationConverter jwtAuthenticationConverter() {

        JwtGrantedAuthoritiesConverter authoritiesConverter =
            new JwtGrantedAuthoritiesConverter();

        authoritiesConverter.setAuthoritiesClaimName("role");
        authoritiesConverter.setAuthorityPrefix("ROLE_");

        JwtAuthenticationConverter converter =
            new JwtAuthenticationConverter();

        converter.setJwtGrantedAuthoritiesConverter(
            authoritiesConverter
        );

        return converter;
    }

    @Bean
    public SecurityFilterChain securityFilterChain(
            HttpSecurity http,
            JwtAuthenticationConverter jwtConverter,
            AuditService auditService)
            throws Exception {

        http
            .csrf(AbstractHttpConfigurer::disable)
            .formLogin(AbstractHttpConfigurer::disable)
            .httpBasic(AbstractHttpConfigurer::disable)

            .sessionManagement(session ->
                session.sessionCreationPolicy(
                    SessionCreationPolicy.STATELESS
                )
            )

            .authorizeHttpRequests(auth -> auth

                .dispatcherTypeMatchers(
                    DispatcherType.ERROR
                ).permitAll()

                .requestMatchers(
                    "/api/health",
                    "/api/auth/login"
                ).permitAll()

                .requestMatchers(
                    "/api/admin/**",
                    "/api/payments/**"
                ).hasRole("ADMIN")

                .requestMatchers(
                    org.springframework.http.HttpMethod.PUT,
                    "/api/approvals/{id}/decision"
                ).hasAnyRole("MANAGER", "ADMIN")

                .requestMatchers(
                    org.springframework.http.HttpMethod.POST,
                    "/api/approvals/request/{workflowId}"
                ).hasAnyRole("EMPLOYEE", "MANAGER", "ADMIN")

                .requestMatchers(
                    org.springframework.http.HttpMethod.GET,
                    "/api/approvals",
                    "/api/approvals/summary",
                    "/api/approvals/{id}",
                    "/api/approvals/workflow/{workflowId}"
                ).hasAnyRole("EMPLOYEE", "MANAGER", "ADMIN")

                .requestMatchers(
                        org.springframework.http.HttpMethod.POST,
                        "/api/approvals/{approvalId}/execute"
                ).hasAnyRole("EMPLOYEE", "MANAGER", "ADMIN")
                .requestMatchers("/api/approvals/**").denyAll()

                .requestMatchers(
                    "/api/auth/me",
                    "/api/intents/**",
                    "/api/policies/**"
                ).hasAnyRole(
                    "EMPLOYEE",
                    "MANAGER",
                    "ADMIN"
                )

                .requestMatchers(
                    org.springframework.http.HttpMethod.POST,
                    "/api/workflows/plan",
                    "/api/workflows/execute",
                    "/api/workflows/{workflowId}/execute"
                ).hasAnyRole(
                    "EMPLOYEE",
                    "MANAGER",
                    "ADMIN"
                )

                .requestMatchers(
                    org.springframework.http.HttpMethod.GET,
                    "/api/workflows/{workflowId}",
                    "/api/dashboard/summary",
                    "/api/history/workflows",
                    "/api/history/executions",
                    "/api/history/executions/{executionId}",
                    "/api/history/workflows/{workflowId}/executions"
                ).hasAnyRole(
                    "EMPLOYEE",
                    "MANAGER",
                    "ADMIN"
                )

                .requestMatchers(
                    org.springframework.http.HttpMethod.GET,
                    "/api/audit/events"
                ).hasAnyRole(
                    "EMPLOYEE",
                    "MANAGER",
                    "ADMIN"
                )

                .requestMatchers("/api/audit/**").denyAll()

                .anyRequest().denyAll()
            )

            .oauth2ResourceServer(oauth2 ->
                oauth2.jwt(jwt ->
                    jwt.jwtAuthenticationConverter(
                        jwtConverter
                    )
                )
            );

        http.addFilterAfter(
                new SecurityAuditFilter(auditService),
                SecurityContextHolderFilter.class
        );

        return http.build();
    }
}
