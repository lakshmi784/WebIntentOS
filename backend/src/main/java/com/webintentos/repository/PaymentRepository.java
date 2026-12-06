package com.webintentos.repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import jakarta.persistence.LockModeType;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.webintentos.entity.Payment;

public interface PaymentRepository extends JpaRepository<Payment, Long> {

    List<Payment> findByPaymentStatusIgnoreCase(
            String paymentStatus
    );

    List<Payment> findByPaymentStatusIgnoreCaseAndCreatedAtBetween(
            String paymentStatus,
            LocalDateTime start,
            LocalDateTime end
    );

    List<Payment> findByPaymentStatusIgnoreCaseAndResolvedFalse(
            String paymentStatus
    );

    long countByPaymentStatusIgnoreCase(
            String paymentStatus
    );

    long countByResolvedFalse();

    long countByPaymentStatusIgnoreCaseAndResolvedFalse(
            String paymentStatus
    );

    @Query("""
        SELECT p FROM Payment p
        WHERE UPPER(p.paymentStatus) = 'FAILED'
        AND p.resolved = false
        AND (
            p.assignedTeam IS NULL
            OR TRIM(p.assignedTeam) = ''
        )
        ORDER BY p.id ASC
        """)
    List<Payment> findEligiblePayments();

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT p FROM Payment p WHERE p.id = :id")
    Optional<Payment> findPaymentForUpdate(
            @Param("id") Long id
    );
}
