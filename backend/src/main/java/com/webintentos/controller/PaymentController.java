
package com.webintentos.controller;

import java.util.List;
import java.util.Map;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.webintentos.entity.Payment;
import com.webintentos.service.PaymentService;

@RestController
@RequestMapping("/api/payments")
public class PaymentController {

    private final PaymentService paymentService;

    public PaymentController(PaymentService paymentService) {
        this.paymentService = paymentService;
    }

    // Get all payment records.
    @GetMapping
    public List<Payment> getAllPayments() {
        return paymentService.getAllPayments();
    }

    // Get all failed payments.
    @GetMapping("/failed")
    public List<Payment> getFailedPayments() {
        return paymentService.getFailedPayments();
    }

    // Get failed payments created today.
    @GetMapping("/failed/today")
    public List<Payment> getFailedPaymentsToday() {
        return paymentService.getFailedPaymentsToday();
    }

    // Get unresolved failed payments.
    @GetMapping("/unresolved")
    public List<Payment> getUnresolvedPayments() {
        return paymentService.getUnresolvedFailedPayments();
    }

    // Get payment statistics.
    @GetMapping("/summary")
    public Map<String, Long> getPaymentSummary() {
        return paymentService.getPaymentSummary();
    }

    // Get failed payment counts grouped by failure reason.
    @GetMapping("/failure-reasons")
    public Map<String, Long> getFailureReasonSummary() {
        return paymentService.getFailureReasonSummary();
    }
}
