package com.example.workflow.controller;

import com.example.workflow.entity.User;
import com.example.workflow.entity.UserRole;
import com.example.workflow.repository.AuditLogRepository;
import com.example.workflow.repository.RefreshTokenRepository;
import com.example.workflow.repository.TaskRepository;
import com.example.workflow.repository.UserRepository;
import com.example.workflow.security.CustomUserDetails;
import com.example.workflow.security.JwtTokenProvider;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.util.Map;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class AdminControllerIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private TaskRepository taskRepository;

    @Autowired
    private AuditLogRepository auditLogRepository;

    @Autowired
    private RefreshTokenRepository refreshTokenRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private JwtTokenProvider jwtTokenProvider;

    @BeforeEach
    void setUp() {
        auditLogRepository.deleteAll();
        refreshTokenRepository.deleteAll();
        taskRepository.deleteAll();
        userRepository.deleteAll();
    }

    @Test
    void admin_shouldSeeAuditLogs() throws Exception {
        String userToken = createTokenFor("worker-user", UserRole.USER);
        String adminToken = createTokenFor("audit-admin", UserRole.ADMIN);

        mockMvc.perform(post("/api/tasks")
                        .header(HttpHeaders.AUTHORIZATION, bearer(userToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "title", "Create audit event",
                                "description", "This task should produce an audit log",
                                "priority", "HIGH"
                        ))))
                .andExpect(status().isCreated());

        mockMvc.perform(get("/api/admin/audit-logs")
                        .header(HttpHeaders.AUTHORIZATION, bearer(adminToken))
                        .param("page", "0")
                        .param("size", "10"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.totalElements").value(1))
                .andExpect(jsonPath("$.data.content[0].action").value("TASK_CREATE"))
                .andExpect(jsonPath("$.data.content[0].actorUsername").value("worker-user"));
    }

    @Test
    void user_shouldReceiveForbiddenForAuditLogs() throws Exception {
        String userToken = createTokenFor("regular-user", UserRole.USER);

        mockMvc.perform(get("/api/admin/audit-logs")
                        .header(HttpHeaders.AUTHORIZATION, bearer(userToken))
                        .param("page", "0")
                        .param("size", "10"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.message").value("You do not have permission to access this resource"));
    }

    private String createTokenFor(String username, UserRole role) {
        User user = new User();
        user.setUsername(username);
        user.setDisplayName(role == UserRole.ADMIN ? "Admin Account" : "Worker Account");
        user.setPassword(passwordEncoder.encode("secret123"));
        user.setRole(role);
        User saved = userRepository.save(user);
        return jwtTokenProvider.generateToken(new CustomUserDetails(saved.getId(), saved.getUsername(), saved.getPassword(), saved.getRole()));
    }

    private String bearer(String token) {
        return "Bearer " + token;
    }
}
