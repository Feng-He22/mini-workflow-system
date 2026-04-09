package com.example.workflow.controller;

import com.example.workflow.dto.common.ApiResponse;
import com.example.workflow.dto.task.PagedResponse;
import com.example.workflow.dto.task.ReminderResponse;
import com.example.workflow.dto.task.TaskCreateRequest;
import com.example.workflow.dto.task.TaskResponse;
import com.example.workflow.dto.task.TaskStatusUpdateRequest;
import com.example.workflow.dto.task.TaskUpdateRequest;
import com.example.workflow.entity.TaskPriority;
import com.example.workflow.entity.TaskStatus;
import com.example.workflow.security.CustomUserDetails;
import com.example.workflow.service.TaskService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDateTime;

@Tag(name = "Task API")
@RestController
@RequestMapping("/api/tasks")
public class TaskController {

    private final TaskService taskService;

    public TaskController(TaskService taskService) {
        this.taskService = taskService;
    }

    @Operation(summary = "Create a task")
    @PostMapping
    public ResponseEntity<ApiResponse<TaskResponse>> createTask(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @Valid @RequestBody TaskCreateRequest request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success("Task created successfully", taskService.createTask(userDetails.getId(), request)));
    }

    @Operation(summary = "Get paged tasks")
    @GetMapping
    public ResponseEntity<ApiResponse<PagedResponse<TaskResponse>>> getTasks(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(required = false) TaskStatus status,
            @RequestParam(required = false) TaskPriority priority,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime dueAfter,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime dueBefore
    ) {
        return ResponseEntity.ok(ApiResponse.success(
                "Tasks loaded successfully",
                taskService.getTasks(userDetails.getId(), page, size, status, priority, keyword, dueAfter, dueBefore)
        ));
    }

    @Operation(summary = "Get one task")
    @GetMapping("/{taskId}")
    public ResponseEntity<ApiResponse<TaskResponse>> getTask(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @PathVariable Long taskId
    ) {
        return ResponseEntity.ok(ApiResponse.success("Task loaded successfully", taskService.getTask(userDetails.getId(), taskId)));
    }

    @Operation(summary = "Update a task")
    @PutMapping("/{taskId}")
    public ResponseEntity<ApiResponse<TaskResponse>> updateTask(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @PathVariable Long taskId,
            @Valid @RequestBody TaskUpdateRequest request
    ) {
        return ResponseEntity.ok(ApiResponse.success(
                "Task updated successfully",
                taskService.updateTask(userDetails.getId(), taskId, request)
        ));
    }

    @Operation(summary = "Update task status")
    @PatchMapping("/{taskId}/status")
    public ResponseEntity<ApiResponse<TaskResponse>> updateTaskStatus(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @PathVariable Long taskId,
            @Valid @RequestBody TaskStatusUpdateRequest request
    ) {
        return ResponseEntity.ok(ApiResponse.success(
                "Task status updated successfully",
                taskService.updateStatus(userDetails.getId(), taskId, request.getStatus())
        ));
    }

    @Operation(summary = "Delete a task")
    @DeleteMapping("/{taskId}")
    public ResponseEntity<ApiResponse<Void>> deleteTask(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @PathVariable Long taskId
    ) {
        taskService.deleteTask(userDetails.getId(), taskId);
        return ResponseEntity.ok(ApiResponse.success("Task deleted successfully", null));
    }

    @Operation(summary = "Get upcoming reminders")
    @GetMapping("/reminders/upcoming")
    public ResponseEntity<ApiResponse<ReminderResponse>> getUpcomingReminders(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @RequestParam(defaultValue = "24") long hours
    ) {
        return ResponseEntity.ok(ApiResponse.success(
                "Upcoming reminders loaded successfully",
                taskService.getUpcomingReminders(userDetails.getId(), hours)
        ));
    }
}
