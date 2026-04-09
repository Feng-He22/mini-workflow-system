package com.example.workflow.service;

import com.example.workflow.dto.task.TaskCreateRequest;
import com.example.workflow.dto.task.TaskResponse;
import com.example.workflow.entity.Task;
import com.example.workflow.entity.TaskPriority;
import com.example.workflow.entity.TaskStatus;
import com.example.workflow.entity.User;
import com.example.workflow.entity.UserRole;
import com.example.workflow.repository.TaskRepository;
import com.example.workflow.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class TaskServiceTest {

    @Mock
    private TaskRepository taskRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private AuditLogService auditLogService;

    @InjectMocks
    private TaskService taskService;

    @Test
    void createTask_shouldBindOwnerAndReturnTaskResponse() {
        User owner = new User();
        owner.setId(1L);
        owner.setUsername("tester");
        owner.setDisplayName("Test User");
        owner.setRole(UserRole.USER);

        TaskCreateRequest request = new TaskCreateRequest();
        request.setTitle("Write API docs");
        request.setDescription("Add Swagger summary and sample responses");
        request.setPriority(TaskPriority.HIGH);
        request.setDueDate(LocalDateTime.of(2026, 4, 10, 9, 0));

        when(userRepository.findById(1L)).thenReturn(Optional.of(owner));
        when(taskRepository.save(any(Task.class))).thenAnswer(invocation -> {
            Task task = invocation.getArgument(0);
            task.setId(100L);
            task.setStatus(TaskStatus.TODO);
            task.setCreatedAt(LocalDateTime.of(2026, 4, 9, 10, 0));
            task.setUpdatedAt(LocalDateTime.of(2026, 4, 9, 10, 0));
            return task;
        });

        TaskResponse response = taskService.createTask(1L, request);

        ArgumentCaptor<Task> captor = ArgumentCaptor.forClass(Task.class);
        verify(taskRepository).save(captor.capture());
        Task savedTask = captor.getValue();

        assertThat(savedTask.getOwner()).isEqualTo(owner);
        assertThat(savedTask.getTitle()).isEqualTo("Write API docs");
        assertThat(savedTask.getPriority()).isEqualTo(TaskPriority.HIGH);

        assertThat(response.getId()).isEqualTo(100L);
        assertThat(response.getOwnerUsername()).isEqualTo("tester");
        assertThat(response.getStatus()).isEqualTo(TaskStatus.TODO);
    }
}
