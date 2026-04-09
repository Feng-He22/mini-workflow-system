package com.example.workflow.dto.admin;

import com.example.workflow.entity.AuditAction;
import com.example.workflow.entity.AuditTargetType;
import com.example.workflow.entity.UserRole;

import java.time.LocalDateTime;

public class AuditLogResponse {

    private Long id;
    private String actorUsername;
    private UserRole actorRole;
    private AuditAction action;
    private AuditTargetType targetType;
    private String targetId;
    private String details;
    private boolean success;
    private LocalDateTime createdAt;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getActorUsername() {
        return actorUsername;
    }

    public void setActorUsername(String actorUsername) {
        this.actorUsername = actorUsername;
    }

    public UserRole getActorRole() {
        return actorRole;
    }

    public void setActorRole(UserRole actorRole) {
        this.actorRole = actorRole;
    }

    public AuditAction getAction() {
        return action;
    }

    public void setAction(AuditAction action) {
        this.action = action;
    }

    public AuditTargetType getTargetType() {
        return targetType;
    }

    public void setTargetType(AuditTargetType targetType) {
        this.targetType = targetType;
    }

    public String getTargetId() {
        return targetId;
    }

    public void setTargetId(String targetId) {
        this.targetId = targetId;
    }

    public String getDetails() {
        return details;
    }

    public void setDetails(String details) {
        this.details = details;
    }

    public boolean isSuccess() {
        return success;
    }

    public void setSuccess(boolean success) {
        this.success = success;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }
}
