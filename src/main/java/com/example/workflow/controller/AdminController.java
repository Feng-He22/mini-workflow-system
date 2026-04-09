package com.example.workflow.controller;

import com.example.workflow.dto.admin.AuditLogResponse;
import com.example.workflow.dto.common.ApiResponse;
import com.example.workflow.dto.task.PagedResponse;
import com.example.workflow.entity.AuditAction;
import com.example.workflow.entity.AuditTargetType;
import com.example.workflow.service.AuditLogService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "Admin API")
@RestController
@RequestMapping("/api/admin")
public class AdminController {

    private final AuditLogService auditLogService;

    public AdminController(AuditLogService auditLogService) {
        this.auditLogService = auditLogService;
    }

    @Operation(summary = "Get paged audit logs")
    @GetMapping("/audit-logs")
    public ResponseEntity<ApiResponse<PagedResponse<AuditLogResponse>>> getAuditLogs(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(required = false) AuditAction action,
            @RequestParam(required = false) AuditTargetType targetType,
            @RequestParam(required = false) String actorUsername
    ) {
        return ResponseEntity.ok(ApiResponse.success(
                "Audit logs loaded successfully",
                auditLogService.getAuditLogs(page, size, action, targetType, actorUsername)
        ));
    }
}
