package com.webintentos.service;

import java.time.LocalDateTime;
import java.util.Set;

import org.springframework.stereotype.Service;

import com.webintentos.dto.IntentResponse;
import com.webintentos.policy.PolicyDecision;
import com.webintentos.policy.PolicyResult;

@Service
public class PolicyValidationService {

    private final IntentService intentService;

    private static final Set<String> READ_ONLY_OPERATIONS = Set.of(
            "RETRIEVE",
            "ANALYZE",
            "GENERATE_REPORT",
            "IDENTIFY_FOLLOW_UP"
    );

    private static final Set<String> SENSITIVE_OPERATIONS = Set.of(
            "ASSIGN_TEAM",
            "MARK_RESOLVED"
    );

    private static final Set<String> ALLOWED_PAYMENT_STATUSES = Set.of(
            "ALL",
            "FAILED",
            "SUCCESS",
            "PENDING"
    );

    private static final Set<String> ALLOWED_DATE_FILTERS = Set.of(
            "ALL_TIME",
            "TODAY",
            "YESTERDAY",
            "THIS_WEEK",
            "LAST_7_DAYS"
    );

    private static final Set<String> ALLOWED_GROUPINGS = Set.of(
            "NONE",
            "FAILURE_REASON"
    );

    public PolicyValidationService(IntentService intentService) {
        this.intentService = intentService;
    }

    public PolicyResult evaluateInstruction(String instruction) {

        IntentResponse intent =
                intentService.interpretIntent(instruction);

        return evaluateIntent(intent);
    }

    public PolicyResult evaluateIntent(IntentResponse intent) {

        if (intent == null) {

            return new PolicyResult(
                    "UNKNOWN",
                    "UNSUPPORTED",
                    PolicyDecision.BLOCKED,
                    "UNKNOWN",
                    false,
                    false,
                    "No valid intent was provided.",
                    LocalDateTime.now()
            );
        }

        if (!intent.supported()) {

            return blocked(
                    intent,
                    "The requested operation is not supported."
            );
        }

        if (!"PAYMENTS".equals(intent.domain())) {

            return blocked(
                    intent,
                    "The requested domain is not permitted."
            );
        }

        if (intent.paymentStatus() == null
                || !ALLOWED_PAYMENT_STATUSES.contains(
                        intent.paymentStatus())) {

            return blocked(
                    intent,
                    "Invalid payment status filter."
            );
        }

        if (intent.dateFilter() == null
                || !ALLOWED_DATE_FILTERS.contains(
                        intent.dateFilter())) {

            return blocked(
                    intent,
                    "Invalid date filter."
            );
        }

        if (intent.groupBy() == null
                || !ALLOWED_GROUPINGS.contains(
                        intent.groupBy())) {

            return blocked(
                    intent,
                    "Invalid grouping option."
            );
        }

        String operation = intent.operation();

        if (operation == null) {

            return blocked(
                    intent,
                    "No valid operation was identified."
            );
        }

        if (SENSITIVE_OPERATIONS.contains(operation)) {

            return new PolicyResult(
                    intent.domain(),
                    operation,
                    PolicyDecision.APPROVAL_REQUIRED,
                    "HIGH",
                    true,
                    false,
                    "Human approval and confirmed action details are required before modifying payment records.",
                    LocalDateTime.now()
            );
        }

        if (READ_ONLY_OPERATIONS.contains(operation)) {

            return new PolicyResult(
                    intent.domain(),
                    operation,
                    PolicyDecision.ALLOWED,
                    "LOW",
                    false,
                    true,
                    "Read-only operation permitted by operation policy. User authorization must still be verified.",
                    LocalDateTime.now()
            );
        }

        return blocked(
                intent,
                "The operation is not included in the permitted operation list."
        );
    }

    private PolicyResult blocked(
            IntentResponse intent,
            String reason) {

        return new PolicyResult(
                intent.domain(),
                intent.operation(),
                PolicyDecision.BLOCKED,
                "HIGH",
                false,
                false,
                reason,
                LocalDateTime.now()
        );
    }
}
