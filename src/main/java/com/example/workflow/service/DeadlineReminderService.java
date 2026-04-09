package com.example.workflow.service;

import com.example.workflow.dto.task.TaskResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class DeadlineReminderService {

    private static final Logger log = LoggerFactory.getLogger(DeadlineReminderService.class);

    private final TaskService taskService;
    private final long reminderWindowHours;

    public DeadlineReminderService(TaskService taskService, @Value("${app.reminder.window-hours}") long reminderWindowHours) {
        this.taskService = taskService;
        this.reminderWindowHours = reminderWindowHours;
    }

    @Scheduled(cron = "0 0 * * * *")
    public void scanUpcomingDeadlines() {
        List<TaskResponse> tasks = taskService.getGlobalUpcomingTasks(reminderWindowHours);
        if (!tasks.isEmpty()) {
            String reminderTitles = tasks.stream()
                    .limit(5)
                    .map(TaskResponse::getTitle)
                    .reduce((left, right) -> left + ", " + right)
                    .orElse("");
            log.warn("Found {} tasks due within {} hours: {}", tasks.size(), reminderWindowHours, reminderTitles);
        }
    }
}
