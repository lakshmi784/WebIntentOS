package com.webintentos.controller;

import java.time.Instant;
import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import com.webintentos.auth.Role;
import com.webintentos.entity.AuditEvent;
import com.webintentos.entity.User;
import com.webintentos.repository.AuditEventRepository;
import com.webintentos.security.CurrentUserService;

@RestController
@RequestMapping("/api/audit")
public class AuditController {

    private final AuditEventRepository auditRepository;
    private final CurrentUserService currentUserService;

    public AuditController(
            AuditEventRepository auditRepository,
            CurrentUserService currentUserService
    ) {
        this.auditRepository = auditRepository;
        this.currentUserService = currentUserService;
    }

    @GetMapping("/events")
    public AuditPageResponse getEvents(
            @RequestParam(name = "page", defaultValue = "0")
            int page,

            @RequestParam(name = "size", defaultValue = "50")
            int size,

            @RequestParam(name = "action", required = false)
            String action
    ) {

        User user = currentUserService.getCurrentUser();

        if (page < 0 || page > 10000 || size < 1 || size > 100) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Invalid pagination parameters"
            );
        }

        String filter = action == null ? "" : action.trim();

        if (filter.length() > 80
                || (!filter.isEmpty()
                    && !filter.matches("[A-Z_]+"))) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Invalid audit action filter"
            );
        }

        Pageable pageable = PageRequest.of(
                page,
                size,
                Sort.by(
                    Sort.Order.desc("createdAt"),
                    Sort.Order.desc("id")
                )
        );

        Page<AuditEvent> events;

        if (user.getRole() == Role.ADMIN) {

            events = filter.isEmpty()
                    ? auditRepository.findAll(pageable)
                    : auditRepository.findByAction(
                            filter,
                            pageable
                    );

        } else {

            events = filter.isEmpty()
                    ? auditRepository.findByActorUserId(
                            user.getId(),
                            pageable
                    )
                    : auditRepository.findByActorUserIdAndAction(
                            user.getId(),
                            filter,
                            pageable
                    );
        }

        List<AuditEventResponse> records = events.getContent()
                .stream()
                .map(AuditController::toResponse)
                .toList();

        return new AuditPageResponse(
                records,
                events.getNumber(),
                events.getSize(),
                events.getTotalElements(),
                events.getTotalPages(),
                events.hasNext()
        );
    }

    private static AuditEventResponse toResponse(
            AuditEvent event
    ) {
        return new AuditEventResponse(
                event.getId(),
                event.getActorUserId(),
                event.getActorRole(),
                event.getAction(),
                event.getOutcome(),
                event.getWorkflowId(),
                event.getApprovalId(),
                event.getDetails(),
                event.getCreatedAt()
        );
    }

    public record AuditEventResponse(
            Long id,
            Long actorUserId,
            String actorRole,
            String action,
            String outcome,
            String workflowId,
            Long approvalId,
            String details,
            Instant createdAt
    ) {}

    public record AuditPageResponse(
            List<AuditEventResponse> events,
            int page,
            int size,
            long totalElements,
            int totalPages,
            boolean hasNext
    ) {}
}
