package com.webintentos.service;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.TemporalAdjusters;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;

import com.webintentos.entity.Payment;
import com.webintentos.repository.PaymentRepository;

@Service
public class PaymentService {

    private final PaymentRepository paymentRepository;

    public PaymentService(PaymentRepository paymentRepository) {
        this.paymentRepository = paymentRepository;
    }

    public List<Payment> getAllPayments() {
        return paymentRepository.findAll();
    }

    public List<Payment> getFailedPayments() {
        return paymentRepository
                .findByPaymentStatusIgnoreCase("FAILED");
    }

    public List<Payment> getFailedPaymentsToday() {
        return getFilteredPayments("FAILED", "TODAY");
    }

    public List<Payment> getUnresolvedFailedPayments() {
        return paymentRepository
                .findByPaymentStatusIgnoreCaseAndResolvedFalse("FAILED");
    }

    // Dynamic filtering for workflow execution.
    public List<Payment> getFilteredPayments(
            String paymentStatus,
            String dateFilter) {

        Set<String> allowedStatuses = Set.of(
                "ALL", "FAILED", "SUCCESS", "PENDING"
        );

        Set<String> allowedDates = Set.of(
                "ALL_TIME", "TODAY", "YESTERDAY",
                "THIS_WEEK", "LAST_7_DAYS"
        );

        if (paymentStatus == null
                || !allowedStatuses.contains(paymentStatus)) {
            throw new IllegalArgumentException(
                    "Invalid payment status filter."
            );
        }

        if (dateFilter == null
                || !allowedDates.contains(dateFilter)) {
            throw new IllegalArgumentException(
                    "Invalid date filter."
            );
        }

        List<Payment> payments =
                "ALL".equals(paymentStatus)
                        ? paymentRepository.findAll()
                        : paymentRepository
                            .findByPaymentStatusIgnoreCase(paymentStatus);

        if ("ALL_TIME".equals(dateFilter)) {
            return payments;
        }

        LocalDate today = LocalDate.now();

        LocalDateTime start = switch (dateFilter) {

            case "TODAY" ->
                    today.atStartOfDay();

            case "YESTERDAY" ->
                    today.minusDays(1).atStartOfDay();

            case "THIS_WEEK" ->
                    today.with(
                        TemporalAdjusters.previousOrSame(
                            DayOfWeek.MONDAY
                        )
                    ).atStartOfDay();

            case "LAST_7_DAYS" ->
                    today.minusDays(6).atStartOfDay();

            default ->
                    throw new IllegalArgumentException(
                            "Unsupported date filter."
                    );
        };

        LocalDateTime end =
                "YESTERDAY".equals(dateFilter)
                        ? today.atStartOfDay()
                        : today.plusDays(1).atStartOfDay();

        return payments.stream()
                .filter(payment -> payment.getCreatedAt() != null)
                .filter(payment ->
                        !payment.getCreatedAt().isBefore(start)
                        && payment.getCreatedAt().isBefore(end)
                )
                .toList();
    }

    public Map<String, Long> getPaymentSummary() {

        Map<String, Long> summary = new LinkedHashMap<>();

        summary.put(
                "totalPayments",
                paymentRepository.count()
        );

        summary.put(
                "successfulPayments",
                paymentRepository.countByPaymentStatusIgnoreCase("SUCCESS")
        );

        summary.put(
                "failedPayments",
                paymentRepository.countByPaymentStatusIgnoreCase("FAILED")
        );

        summary.put(
                "pendingPayments",
                paymentRepository.countByPaymentStatusIgnoreCase("PENDING")
        );

        summary.put(
                "unresolvedPayments",
                paymentRepository
                    .countByPaymentStatusIgnoreCaseAndResolvedFalse("FAILED")
        );

        return summary;
    }

    public Map<String, Long> getFailureReasonSummary() {

        List<Payment> failedPayments = getFailedPayments();

        return failedPayments.stream()
                .collect(Collectors.groupingBy(
                        payment -> {

                            String reason = payment.getFailureReason();

                            if (reason == null || reason.isBlank()) {
                                return "Unspecified";
                            }

                            return reason;
                        },
                        LinkedHashMap::new,
                        Collectors.counting()
                ));
    }
}
