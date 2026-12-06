package com.webintentos.service;

import java.util.Locale;

import org.springframework.stereotype.Service;

import com.webintentos.dto.IntentResponse;
import com.webintentos.intent.IntentOperation;

@Service
public class IntentService {

    public IntentResponse interpretIntent(String instruction) {

        if (instruction == null || instruction.isBlank()) {
            return unsupported(
                    instruction,
                    "Please enter a valid business instruction."
            );
        }

        String original = instruction.trim();

        String text = original
                .toLowerCase(Locale.ROOT)
                .replaceAll("\\s+", " ");

        if (text.length() > 2000) {
            return unsupported(
                    original,
                    "Instruction is too long."
            );
        }

        // Block destructive and unsupported operations.
        if (containsAny(text,
                "delete", "drop", "truncate", "remove",
                "refund", "transfer", "execute sql",
                "bypass", "ignore approval", "send email")) {

            return unsupported(
                    original,
                    "This operation is not supported."
            );
        }

        // Identify the business domain.
        boolean paymentDomain = containsAny(text,
                "payment", "transaction");

        if (!paymentDomain) {
            return unsupported(
                    original,
                    "Currently, only payment-related instructions are supported."
            );
        }

        String domain = "PAYMENTS";

        // Identify payment status.
        String paymentStatus = "ALL";

        if (containsAny(text, "failed", "failure", "unresolved")) {
            paymentStatus = "FAILED";
        } else if (containsAny(text, "successful", "success")) {
            paymentStatus = "SUCCESS";
        } else if (text.contains("pending")) {
            paymentStatus = "PENDING";
        }

        // Identify date filter.
        String dateFilter = "ALL_TIME";

        if (text.contains("today")) {
            dateFilter = "TODAY";
        } else if (text.contains("yesterday")) {
            dateFilter = "YESTERDAY";
        } else if (containsAny(text, "this week", "last 7 days")) {
            dateFilter = text.contains("this week")
                    ? "THIS_WEEK"
                    : "LAST_7_DAYS";
        }

        // Identify grouping requirements.
        String groupBy = "NONE";

        if (containsAny(text,
                "failure reason",
                "failure cause",
                "group by reason",
                "group them by reason")) {

            groupBy = "FAILURE_REASON";
        }

        // Identify the requested operation.
        IntentOperation operation;
        String riskLevel = "LOW";
        boolean approvalRequired = false;

        if (containsAny(text,
                "mark as resolved",
                "mark resolved",
                "resolve payment",
                "mark payment")) {

            operation = IntentOperation.MARK_RESOLVED;
            riskLevel = "HIGH";
            approvalRequired = true;

        } else if (containsAny(text,
                "assign", "reassign")) {

            operation = IntentOperation.ASSIGN_TEAM;
            riskLevel = "HIGH";
            approvalRequired = true;

        } else if (containsAny(text,
                "follow-up", "follow up", "followup")) {

            operation = IntentOperation.IDENTIFY_FOLLOW_UP;

        } else if (containsAny(text,
                "report", "prepare report", "generate report")) {

            operation = IntentOperation.GENERATE_REPORT;

        } else if (containsAny(text,
                "analyze", "analyse", "group",
                "summarize", "summary", "statistics")) {

            operation = IntentOperation.ANALYZE;

        } else if (containsAny(text,
                "find", "show", "list",
                "retrieve", "get", "display")) {

            operation = IntentOperation.RETRIEVE;

        } else {

            return unsupported(
                    original,
                    "Unable to identify a supported operation."
            );
        }

        return new IntentResponse(
                original,
                domain,
                operation.name(),
                paymentStatus,
                dateFilter,
                groupBy,
                riskLevel,
                approvalRequired,
                true,
                "Intent interpreted successfully. No action has been executed."
        );
    }

    private boolean containsAny(String text, String... keywords) {

        for (String keyword : keywords) {

            if (text.contains(keyword)) {
                return true;
            }
        }

        return false;
    }

    private IntentResponse unsupported(
            String instruction,
            String message) {

        return new IntentResponse(
                instruction,
                "UNKNOWN",
                IntentOperation.UNSUPPORTED.name(),
                "NONE",
                "NONE",
                "NONE",
                "UNKNOWN",
                false,
                false,
                message
        );
    }
}
