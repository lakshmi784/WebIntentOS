package com.webintentos.security;

import java.io.IOException;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.web.filter.OncePerRequestFilter;

import com.webintentos.service.AuditService;

public class SecurityAuditFilter extends OncePerRequestFilter {

    private static final Logger log =
            LoggerFactory.getLogger(SecurityAuditFilter.class);

    private final AuditService auditService;

    public SecurityAuditFilter(AuditService auditService) {
        this.auditService = auditService;
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain
    ) throws ServletException, IOException {

        filterChain.doFilter(request, response);

        String path = request.getRequestURI()
                .substring(request.getContextPath().length());

        if (!path.startsWith("/api/")) {
            return;
        }

        int status = response.getStatus();

        boolean loginRequest =
                "/api/auth/login".equals(path)
                && "POST".equals(request.getMethod());

        boolean executionRequest =
                "POST".equals(request.getMethod())
                && (
                    path.matches("/api/approvals/[^/]+/execute")
                    || path.matches("/api/workflows/[^/]+/execute")
                    || "/api/workflows/execute".equals(path)
                );

        boolean approvalRequest =
                path.startsWith("/api/approvals/")
                && (
                    "POST".equals(request.getMethod())
                    || "PUT".equals(request.getMethod())
                );

        String action;
        String outcome;

        if (loginRequest && status == 401) {

            action = "LOGIN_FAILED";
            outcome = "FAILED";

        } else if (
                executionRequest
                && (status == 401
                    || status == 403
                    || status == 409)
        ) {

            action = "EXECUTION_DENIED";
            outcome = "DENIED";

        } else if (
                approvalRequest
                && (status == 401
                    || status == 403
                    || status == 409)
        ) {

            action = "APPROVAL_DENIED";
            outcome = "DENIED";

        } else if (status == 401 || status == 403) {

            action = "ACCESS_DENIED";
            outcome = "DENIED";

        } else {

            return;
        }

        try {

            Long actorUserId = null;
            String actorRole = null;

            Authentication authentication =
                    SecurityContextHolder
                            .getContext()
                            .getAuthentication();

            if (!loginRequest
                    && authentication instanceof
                        JwtAuthenticationToken jwt
                    && jwt.isAuthenticated()) {

                Object claim = jwt.getToken()
                        .getClaims()
                        .get("userId");

                if (claim instanceof Number number) {
                    actorUserId = number.longValue();
                }

                String role = jwt.getToken()
                        .getClaimAsString("role");

                if ("EMPLOYEE".equals(role)
                        || "MANAGER".equals(role)
                        || "ADMIN".equals(role)) {

                    actorRole = role;
                }
            }

            auditService.recordIndependent(
                    actorUserId,
                    actorRole,
                    action,
                    outcome,
                    "Request rejected with HTTP status " + status
            );

        } catch (RuntimeException exception) {

            log.warn(
                "Unable to persist security audit event."
            );
        }
    }
}
