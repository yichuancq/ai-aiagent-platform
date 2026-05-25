package com.aiagent.core.engine;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Task {

    private String id;
    private String name;
    private String description;
    private TaskStatus status;
    private String type;
    private int priority;
    private Map<String, Object> parameters;
    private Object result;
    private String error;
    private long createdAt;
    private long startedAt;
    private long completedAt;
    private List<Task> dependencies;
    private List<Task> subtasks;

    public enum TaskStatus {
        PENDING,
        RUNNING,
        COMPLETED,
        FAILED,
        CANCELLED
    }

    public void addDependency(Task task) {
        if (dependencies == null) {
            dependencies = new ArrayList<>();
        }
        dependencies.add(task);
    }

    public void addSubtask(Task task) {
        if (subtasks == null) {
            subtasks = new ArrayList<>();
        }
        subtasks.add(task);
    }
}
