package com.example.workflow.dto.task;

import com.example.workflow.entity.TaskPriority;
import com.example.workflow.entity.TaskStatus;
import jakarta.validation.constraints.Size;

import java.time.LocalDateTime;

public class TaskUpdateRequest {

    @Size(min = 1, max = 120, message = "Task title length must be between 1 and 120")
    private String title;

    @Size(max = 1000, message = "Task description must not exceed 1000 characters")
    private String description;

    private TaskPriority priority;

    private TaskStatus status;

    private LocalDateTime dueDate;

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public TaskPriority getPriority() {
        return priority;
    }

    public void setPriority(TaskPriority priority) {
        this.priority = priority;
    }

    public TaskStatus getStatus() {
        return status;
    }

    public void setStatus(TaskStatus status) {
        this.status = status;
    }

    public LocalDateTime getDueDate() {
        return dueDate;
    }

    public void setDueDate(LocalDateTime dueDate) {
        this.dueDate = dueDate;
    }
}
