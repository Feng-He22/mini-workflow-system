package com.example.workflow.service;

import com.example.workflow.dto.admin.AuditLogResponse;
import com.example.workflow.dto.task.PagedResponse;
import com.example.workflow.entity.AuditAction;
import com.example.workflow.entity.AuditLog;
import com.example.workflow.entity.AuditTargetType;
import com.example.workflow.entity.User;
import com.example.workflow.repository.AuditLogRepository;
import com.example.workflow.specification.AuditLogSpecifications;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuditLogService {

    private final AuditLogRepository auditLogRepository;

    public AuditLogService(AuditLogRepository auditLogRepository) {
        this.auditLogRepository = auditLogRepository;
    }

    @Transactional
    public void log(User actor, AuditAction action, AuditTargetType targetType, String targetId, String details, boolean success) {
        AuditLog auditLog = new AuditLog();
        auditLog.setActor(actor);
        auditLog.setAction(action);
        auditLog.setTargetType(targetType);
        auditLog.setTargetId(targetId);
        auditLog.setDetails(details);
        auditLog.setSuccess(success);
        auditLogRepository.save(auditLog);
    }

    @Transactional(readOnly = true)
    public PagedResponse<AuditLogResponse> getAuditLogs(int page, int size, AuditAction action, AuditTargetType targetType, String actorUsername) {
        Specification<AuditLog> specification = Specification
                .where(AuditLogSpecifications.hasAction(action))
                .and(AuditLogSpecifications.hasTargetType(targetType))
                .and(AuditLogSpecifications.actorUsernameContains(actorUsername));

        Page<AuditLog> auditLogs = auditLogRepository.findAll(
                specification,
                PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt"))
        );

        PagedResponse<AuditLogResponse> response = new PagedResponse<>();
        response.setContent(auditLogs.map(this::toResponse).getContent());
        response.setPage(auditLogs.getNumber());
        response.setSize(auditLogs.getSize());
        response.setTotalElements(auditLogs.getTotalElements());
        response.setTotalPages(auditLogs.getTotalPages());
        response.setLast(auditLogs.isLast());
        return response;
    }

    private AuditLogResponse toResponse(AuditLog auditLog) {
        AuditLogResponse response = new AuditLogResponse();
        response.setId(auditLog.getId());
        response.setActorUsername(auditLog.getActor() != null ? auditLog.getActor().getUsername() : "anonymous");
        response.setActorRole(auditLog.getActor() != null ? auditLog.getActor().getRole() : null);
        response.setAction(auditLog.getAction());
        response.setTargetType(auditLog.getTargetType());
        response.setTargetId(auditLog.getTargetId());
        response.setDetails(auditLog.getDetails());
        response.setSuccess(auditLog.isSuccess());
        response.setCreatedAt(auditLog.getCreatedAt());
        return response;
    }
}
