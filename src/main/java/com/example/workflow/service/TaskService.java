package com.example.workflow.service;

import com.example.workflow.dto.task.PagedResponse;
import com.example.workflow.dto.task.ReminderResponse;
import com.example.workflow.dto.task.TaskCreateRequest;
import com.example.workflow.dto.task.TaskResponse;
import com.example.workflow.dto.task.TaskUpdateRequest;
import com.example.workflow.entity.AuditAction;
import com.example.workflow.entity.AuditTargetType;
import com.example.workflow.entity.Task;
import com.example.workflow.entity.TaskPriority;
import com.example.workflow.entity.TaskStatus;
import com.example.workflow.entity.User;
import com.example.workflow.exception.ResourceNotFoundException;
import com.example.workflow.repository.TaskRepository;
import com.example.workflow.repository.UserRepository;
import com.example.workflow.specification.TaskSpecifications;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.cache.annotation.Caching;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class TaskService {

    private final TaskRepository taskRepository;
    private final UserRepository userRepository;
    private final AuditLogService auditLogService;

    public TaskService(TaskRepository taskRepository, UserRepository userRepository, AuditLogService auditLogService) {
        this.taskRepository = taskRepository;
        this.userRepository = userRepository;
        this.auditLogService = auditLogService;
    }

    @Transactional
    @Caching(evict = {
            @CacheEvict(cacheNames = "taskPages", allEntries = true),
            @CacheEvict(cacheNames = "taskReminders", allEntries = true)
    })
    public TaskResponse createTask(Long ownerId, TaskCreateRequest request) {
        User owner = userRepository.findById(ownerId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));

        Task task = new Task();
        task.setTitle(request.getTitle().trim());
        task.setDescription(request.getDescription());
        task.setPriority(request.getPriority());
        task.setDueDate(request.getDueDate());
        task.setOwner(owner);

        Task savedTask = taskRepository.save(task);
        auditLogService.log(owner, AuditAction.TASK_CREATE, AuditTargetType.TASK, String.valueOf(savedTask.getId()), "Created task '" + savedTask.getTitle() + "'", true);
        return toTaskResponse(savedTask);
    }

    @Cacheable(cacheNames = "taskPages")
    @Transactional(readOnly = true)
    public PagedResponse<TaskResponse> getTasks(
            Long ownerId,
            int page,
            int size,
            TaskStatus status,
            TaskPriority priority,
            String keyword,
            LocalDateTime dueAfter,
            LocalDateTime dueBefore
    ) {
        Specification<Task> specification = Specification
                .where(TaskSpecifications.belongsTo(ownerId))
                .and(TaskSpecifications.hasStatus(status))
                .and(TaskSpecifications.hasPriority(priority))
                .and(TaskSpecifications.containsKeyword(keyword))
                .and(TaskSpecifications.dueAfter(dueAfter))
                .and(TaskSpecifications.dueBefore(dueBefore));

        Page<Task> tasks = taskRepository.findAll(
                specification,
                PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "updatedAt"))
        );

        PagedResponse<TaskResponse> response = new PagedResponse<>();
        response.setContent(tasks.map(this::toTaskResponse).getContent());
        response.setPage(tasks.getNumber());
        response.setSize(tasks.getSize());
        response.setTotalElements(tasks.getTotalElements());
        response.setTotalPages(tasks.getTotalPages());
        response.setLast(tasks.isLast());
        return response;
    }

    @Cacheable(cacheNames = "taskItem", key = "#ownerId + ':' + #taskId")
    @Transactional(readOnly = true)
    public TaskResponse getTask(Long ownerId, Long taskId) {
        return toTaskResponse(getOwnedTask(ownerId, taskId));
    }

    @Transactional
    @Caching(evict = {
            @CacheEvict(cacheNames = "taskItem", key = "#ownerId + ':' + #taskId"),
            @CacheEvict(cacheNames = "taskPages", allEntries = true),
            @CacheEvict(cacheNames = "taskReminders", allEntries = true)
    })
    public TaskResponse updateTask(Long ownerId, Long taskId, TaskUpdateRequest request) {
        Task task = getOwnedTask(ownerId, taskId);

        if (request.getTitle() != null) {
            task.setTitle(request.getTitle().trim());
        }
        if (request.getDescription() != null) {
            task.setDescription(request.getDescription());
        }
        if (request.getPriority() != null) {
            task.setPriority(request.getPriority());
        }
        if (request.getStatus() != null) {
            task.setStatus(request.getStatus());
        }
        if (request.getDueDate() != null) {
            task.setDueDate(request.getDueDate());
        }

        Task savedTask = taskRepository.save(task);
        auditLogService.log(task.getOwner(), AuditAction.TASK_UPDATE, AuditTargetType.TASK, String.valueOf(savedTask.getId()), "Updated task '" + savedTask.getTitle() + "'", true);
        return toTaskResponse(savedTask);
    }

    @Transactional
    @Caching(evict = {
            @CacheEvict(cacheNames = "taskItem", key = "#ownerId + ':' + #taskId"),
            @CacheEvict(cacheNames = "taskPages", allEntries = true),
            @CacheEvict(cacheNames = "taskReminders", allEntries = true)
    })
    public TaskResponse updateStatus(Long ownerId, Long taskId, TaskStatus status) {
        Task task = getOwnedTask(ownerId, taskId);
        task.setStatus(status);
        Task savedTask = taskRepository.save(task);
        auditLogService.log(task.getOwner(), AuditAction.TASK_STATUS_UPDATE, AuditTargetType.TASK, String.valueOf(savedTask.getId()), "Changed status to " + savedTask.getStatus(), true);
        return toTaskResponse(savedTask);
    }

    @Transactional
    @Caching(evict = {
            @CacheEvict(cacheNames = "taskItem", key = "#ownerId + ':' + #taskId"),
            @CacheEvict(cacheNames = "taskPages", allEntries = true),
            @CacheEvict(cacheNames = "taskReminders", allEntries = true)
    })
    public void deleteTask(Long ownerId, Long taskId) {
        Task task = getOwnedTask(ownerId, taskId);
        auditLogService.log(task.getOwner(), AuditAction.TASK_DELETE, AuditTargetType.TASK, String.valueOf(task.getId()), "Deleted task '" + task.getTitle() + "'", true);
        taskRepository.delete(task);
    }

    @Cacheable(cacheNames = "taskReminders", key = "#ownerId + ':' + #hours")
    @Transactional(readOnly = true)
    public ReminderResponse getUpcomingReminders(Long ownerId, long hours) {
        LocalDateTime now = LocalDateTime.now();
        List<TaskResponse> tasks = taskRepository.findByOwnerIdAndStatusNotAndStatusNotAndDueDateBetween(
                        ownerId,
                        TaskStatus.COMPLETED,
                        TaskStatus.CANCELLED,
                        now,
                        now.plusHours(hours)
                )
                .stream()
                .map(this::toTaskResponse)
                .toList();

        ReminderResponse response = new ReminderResponse();
        response.setHours(hours);
        response.setCount(tasks.size());
        response.setTasks(tasks);
        return response;
    }

    @Transactional(readOnly = true)
    public List<TaskResponse> getGlobalUpcomingTasks(long hours) {
        LocalDateTime now = LocalDateTime.now();
        return taskRepository.findByStatusNotAndStatusNotAndDueDateBetween(
                        TaskStatus.COMPLETED,
                        TaskStatus.CANCELLED,
                        now,
                        now.plusHours(hours)
                )
                .stream()
                .map(this::toTaskResponse)
                .toList();
    }

    private Task getOwnedTask(Long ownerId, Long taskId) {
        Task task = taskRepository.findById(taskId)
                .orElseThrow(() -> new ResourceNotFoundException("Task not found"));
        if (!task.getOwner().getId().equals(ownerId)) {
            throw new ResourceNotFoundException("Task not found or access denied");
        }
        return task;
    }

    private TaskResponse toTaskResponse(Task task) {
        TaskResponse response = new TaskResponse();
        response.setId(task.getId());
        response.setTitle(task.getTitle());
        response.setDescription(task.getDescription());
        response.setStatus(task.getStatus());
        response.setPriority(task.getPriority());
        response.setDueDate(task.getDueDate());
        response.setCreatedAt(task.getCreatedAt());
        response.setUpdatedAt(task.getUpdatedAt());
        response.setOwnerUsername(task.getOwner().getUsername());
        return response;
    }
}
