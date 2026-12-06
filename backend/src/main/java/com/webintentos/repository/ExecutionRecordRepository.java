package com.webintentos.repository;

import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.webintentos.entity.ExecutionRecord;

@Repository
public interface ExecutionRecordRepository
        extends JpaRepository<ExecutionRecord, String> {

    List<ExecutionRecord> findAllByOrderByStartedAtDesc();

    List<ExecutionRecord>
        findByWorkflow_WorkflowIdOrderByStartedAtDesc(
            String workflowId
        );

    long countByStatus(String status);

    Page<ExecutionRecord> findByWorkflow_OwnerUserId(
        Long ownerUserId,
        Pageable pageable
    );

    long countByWorkflow_OwnerUserId(
        Long ownerUserId
    );

    long countByWorkflow_OwnerUserIdAndStatus(
        Long ownerUserId,
        String status
    );

    java.util.Optional<ExecutionRecord>
        findFirstByWorkflow_WorkflowIdOrderByStartedAtDescExecutionIdDesc(
            String workflowId
        );
}
