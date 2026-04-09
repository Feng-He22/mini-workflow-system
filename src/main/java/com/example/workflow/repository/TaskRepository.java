package com.example.workflow.repository;

import com.example.workflow.entity.Task;
import com.example.workflow.entity.TaskStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import java.time.LocalDateTime;
import java.util.List;

public interface TaskRepository extends JpaRepository<Task, Long>, JpaSpecificationExecutor<Task> {

    List<Task> findByOwnerIdAndStatusNotAndStatusNotAndDueDateBetween(
            Long ownerId,
            TaskStatus firstExcludedStatus,
            TaskStatus secondExcludedStatus,
            LocalDateTime start,
            LocalDateTime end
    );

    List<Task> findByStatusNotAndStatusNotAndDueDateBetween(
            TaskStatus firstExcludedStatus,
            TaskStatus secondExcludedStatus,
            LocalDateTime start,
            LocalDateTime end
    );
}
