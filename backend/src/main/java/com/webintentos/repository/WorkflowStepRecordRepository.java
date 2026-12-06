package com.webintentos.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import com.webintentos.entity.WorkflowStepRecord;
import java.util.List;

public interface WorkflowStepRecordRepository
        extends JpaRepository<WorkflowStepRecord, Long> {

    List<WorkflowStepRecord>
        findByWorkflow_WorkflowIdOrderByStepNumberAsc(
            String workflowId
        );
}
