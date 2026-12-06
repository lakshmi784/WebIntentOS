package com.webintentos.repository;

import com.webintentos.entity.ApprovalRequest;
import com.webintentos.approval.ApprovalStatus;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Repository;

import jakarta.persistence.LockModeType;

import java.util.Optional;

@Repository
public interface ApprovalRequestRepository
        extends JpaRepository<ApprovalRequest, Long> {

    Optional<ApprovalRequest> findByWorkflow_WorkflowId(
            String workflowId
    );

    boolean existsByWorkflow_WorkflowId(
            String workflowId
    );

    Page<ApprovalRequest> findByStatus(
            ApprovalStatus status,
            Pageable pageable
    );

    Page<ApprovalRequest> findByRequestedBy_Id(
            Long userId,
            Pageable pageable
    );

    Page<ApprovalRequest> findByRequestedBy_IdAndStatus(
            Long userId,
            ApprovalStatus status,
            Pageable pageable
    );

    long countByStatus(ApprovalStatus status);

    long countByRequestedBy_IdAndStatus(
            Long userId,
            ApprovalStatus status
    );

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT a FROM ApprovalRequest a WHERE a.id = :id")
    Optional<ApprovalRequest> findByIdForUpdate(
            @Param("id") Long id
    );

    long countByExecutedAtIsNotNull();

    long countByRequestedBy_IdAndExecutedAtIsNotNull(Long userId);
}
