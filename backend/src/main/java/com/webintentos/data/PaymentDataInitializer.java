
package com.webintentos.data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

import com.webintentos.entity.Payment;
import com.webintentos.repository.PaymentRepository;

@Component
public class PaymentDataInitializer implements CommandLineRunner {

    private static final Logger log =
            LoggerFactory.getLogger(PaymentDataInitializer.class);

    private final PaymentRepository paymentRepository;

    public PaymentDataInitializer(PaymentRepository paymentRepository) {
        this.paymentRepository = paymentRepository;
    }

    @Override
    public void run(String... args) {

        // Avoid inserting duplicate sample data on application restarts.
        if (paymentRepository.count() > 0) {
            log.info("Payment records already exist. Sample data insertion skipped.");
            return;
        }

        LocalDate today = LocalDate.now();

        List<Payment> payments = new ArrayList<>();

        // 8 successful payments
        payments.add(createPayment("PAY-1001", "2499.00", "SUCCESS", null,
                today.atTime(9, 5), null, true));

        payments.add(createPayment("PAY-1002", "1299.00", "SUCCESS", null,
                today.atTime(9, 22), null, true));

        payments.add(createPayment("PAY-1003", "799.00", "SUCCESS", null,
                today.minusDays(1).atTime(16, 15), null, true));

        payments.add(createPayment("PAY-1004", "5400.00", "SUCCESS", null,
                today.atTime(10, 5), null, true));

        payments.add(createPayment("PAY-1005", "1599.00", "SUCCESS", null,
                today.minusDays(2).atTime(11, 40), null, true));

        payments.add(createPayment("PAY-1006", "3200.00", "SUCCESS", null,
                today.atTime(10, 45), null, true));

        payments.add(createPayment("PAY-1007", "499.00", "SUCCESS", null,
                today.minusDays(1).atTime(13, 25), null, true));

        payments.add(createPayment("PAY-1008", "8999.00", "SUCCESS", null,
                today.minusDays(3).atTime(15, 15), null, true));

        // 12 failed payments
        payments.add(createPayment("PAY-2001", "1200.00", "FAILED",
                "INSUFFICIENT_FUNDS", today.atTime(8, 12), "Unassigned", false));

        payments.add(createPayment("PAY-2002", "2499.00", "FAILED",
                "BANK_SERVER_UNAVAILABLE", today.atTime(8, 35), "Unassigned", false));

        payments.add(createPayment("PAY-2003", "899.00", "FAILED",
                "PAYMENT_TIMEOUT", today.atTime(9, 10), "Unassigned", false));

        payments.add(createPayment("PAY-2004", "3200.00", "FAILED",
                "INVALID_ACCOUNT", today.atTime(9, 28), "Unassigned", false));

        payments.add(createPayment("PAY-2005", "1500.00", "FAILED",
                "INSUFFICIENT_FUNDS", today.atTime(9, 45), "Unassigned", false));

        payments.add(createPayment("PAY-2006", "5600.00", "FAILED",
                "BANK_SERVER_UNAVAILABLE", today.atTime(10, 0), "Unassigned", false));

        payments.add(createPayment("PAY-2007", "799.00", "FAILED",
                "PAYMENT_TIMEOUT", today.atTime(10, 20), "Unassigned", false));

        payments.add(createPayment("PAY-2008", "2200.00", "FAILED",
                "INSUFFICIENT_FUNDS", today.atTime(10, 40), "Finance Team", true));

        payments.add(createPayment("PAY-2009", "1800.00", "FAILED",
                "PAYMENT_TIMEOUT", today.minusDays(1).atTime(14, 15), "Unassigned", false));

        payments.add(createPayment("PAY-2010", "3100.00", "FAILED",
                "BANK_SERVER_UNAVAILABLE", today.minusDays(1).atTime(15, 30), "Unassigned", false));

        payments.add(createPayment("PAY-2011", "950.00", "FAILED",
                "INVALID_ACCOUNT", today.minusDays(2).atTime(12, 20), "Unassigned", false));

        payments.add(createPayment("PAY-2012", "4200.00", "FAILED",
                "INSUFFICIENT_FUNDS", today.minusDays(3).atTime(17, 10), "Unassigned", false));

        // 4 pending payments
        payments.add(createPayment("PAY-3001", "1299.00", "PENDING",
                null, today.atTime(10, 15), null, false));

        payments.add(createPayment("PAY-3002", "3500.00", "PENDING",
                null, today.atTime(10, 30), null, false));

        payments.add(createPayment("PAY-3003", "650.00", "PENDING",
                null, today.minusDays(1).atTime(17, 15), null, false));

        payments.add(createPayment("PAY-3004", "7000.00", "PENDING",
                null, today.minusDays(2).atTime(11, 30), null, false));

        paymentRepository.saveAll(payments);

        log.info("Successfully inserted {} synthetic payment records.",
                payments.size());
    }

    private Payment createPayment(
            String reference,
            String amount,
            String status,
            String failureReason,
            LocalDateTime createdAt,
            String assignedTeam,
            boolean resolved) {

        Payment payment = new Payment();

        payment.setPaymentReference(reference);
        payment.setAmount(new BigDecimal(amount));
        payment.setCurrency("INR");
        payment.setPaymentStatus(status);
        payment.setFailureReason(failureReason);
        payment.setCreatedAt(createdAt);
        payment.setAssignedTeam(assignedTeam);
        payment.setResolved(resolved);

        return payment;
    }
}
