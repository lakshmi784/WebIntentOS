package com.webintentos.approval;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import com.webintentos.entity.Payment;

public record PaymentScopeItem(
        Long paymentId,
        String paymentReference,
        BigDecimal amount,
        String currency,
        String paymentStatus,
        String failureReason,
        LocalDateTime createdAt,
        String assignedTeam,
        boolean resolved
) {

    public static PaymentScopeItem fromPayment(Payment payment) {
        return new PaymentScopeItem(
                payment.getId(),
                payment.getPaymentReference(),
                payment.getAmount(),
                payment.getCurrency(),
                payment.getPaymentStatus(),
                payment.getFailureReason(),
                payment.getCreatedAt(),
                payment.getAssignedTeam(),
                payment.isResolved()
        );
    }
}
