package com.example.workflow.specification;

import com.example.workflow.entity.AuditAction;
import com.example.workflow.entity.AuditLog;
import com.example.workflow.entity.AuditTargetType;
import org.springframework.data.jpa.domain.Specification;

public final class AuditLogSpecifications {

    private AuditLogSpecifications() {
    }

    public static Specification<AuditLog> hasAction(AuditAction action) {
        return (root, query, cb) -> action == null ? cb.conjunction() : cb.equal(root.get("action"), action);
    }

    public static Specification<AuditLog> hasTargetType(AuditTargetType targetType) {
        return (root, query, cb) -> targetType == null ? cb.conjunction() : cb.equal(root.get("targetType"), targetType);
    }

    public static Specification<AuditLog> actorUsernameContains(String username) {
        return (root, query, cb) -> {
            if (username == null || username.isBlank()) {
                return cb.conjunction();
            }
            return cb.like(cb.lower(root.get("actor").get("username")), "%" + username.trim().toLowerCase() + "%");
        };
    }

    public static Specification<AuditLog> actorIdEquals(Long actorId) {
        return (root, query, cb) -> actorId == null ? cb.conjunction() : cb.equal(root.get("actor").get("id"), actorId);
    }
}
