package com.webintentos.execution;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

import com.webintentos.entity.Payment;

public record PaymentExecutionResult(

        String operation,
        String paymentStatus,
        String dateFilter,

        long totalPayments,
        long successfulPayments,
        long failedPayments,
        long pendingPayments,
        long unresolvedPayments,

        BigDecimal totalAmount,
        Map<String, BigDecimal> amountsByCurrency,

        Map<String, Long> failureReasons,

        List<Payment> payments,
        List<Payment> followUpPayments,

        String report,
        String message

) {
}
