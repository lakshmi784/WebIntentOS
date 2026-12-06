package com.webintentos.repository;

import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.webintentos.entity.WorkflowRecord;

@Repository
public interface WorkflowRecordRepository
        extends JpaRepository<WorkflowRecord, String> {

    List<WorkflowRecord> findAllByOrderByCreatedAtDesc();

    long countByStatus(String status);

    Page<WorkflowRecord> findByOwnerUserId(
        Long ownerUserId,
        Pageable pageable
    );

    long countByOwnerUserId(Long ownerUserId);

    long countByOwnerUserIdAndStatus(
        Long ownerUserId,
        String status
    );
}
