package com.webintentos.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import com.webintentos.entity.ExecutionStepRecord;
import java.util.List;

public interface ExecutionStepRecordRepository
        extends JpaRepository<ExecutionStepRecord, Long> {

    List<ExecutionStepRecord>
        findByExecution_ExecutionIdOrderByStepNumberAsc(
            String executionId
        );
}
