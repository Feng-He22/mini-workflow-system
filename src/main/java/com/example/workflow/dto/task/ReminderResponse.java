package com.example.workflow.dto.task;

import java.io.Serializable;
import java.util.List;

public class ReminderResponse implements Serializable {

    private long hours;
    private int count;
    private List<TaskResponse> tasks;

    public long getHours() {
        return hours;
    }

    public void setHours(long hours) {
        this.hours = hours;
    }

    public int getCount() {
        return count;
    }

    public void setCount(int count) {
        this.count = count;
    }

    public List<TaskResponse> getTasks() {
        return tasks;
    }

    public void setTasks(List<TaskResponse> tasks) {
        this.tasks = tasks;
    }
}
