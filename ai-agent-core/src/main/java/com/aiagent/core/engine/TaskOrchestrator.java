package com.aiagent.core.engine;

import lombok.extern.slf4j.Slf4j;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.PriorityBlockingQueue;
import java.util.stream.Collectors;

@Slf4j
public class TaskOrchestrator {

    private final PriorityBlockingQueue<Task> taskQueue = new PriorityBlockingQueue<>(
            100,
            (a, b) -> Integer.compare(b.getPriority(), a.getPriority())
    );

    private final ConcurrentHashMap<String, Task> taskMap = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<String, List<Task>> taskDependencies = new ConcurrentHashMap<>();

    public String submitTask(Task task) {
        task.setId(UUID.randomUUID().toString());
        task.setStatus(Task.TaskStatus.PENDING);
        task.setCreatedAt(System.currentTimeMillis());
        taskMap.put(task.getId(), task);
        taskQueue.offer(task);
        log.info("Submitted task: {} (priority: {})", task.getName(), task.getPriority());
        return task.getId();
    }

    public Task getNextTask() {
        while (true) {
            Task task = taskQueue.poll();
            if (task == null) return null;

            if (canExecute(task)) {
                task.setStatus(Task.TaskStatus.RUNNING);
                task.setStartedAt(System.currentTimeMillis());
                return task;
            } else {
                taskQueue.offer(task);
                try {
                    Thread.sleep(100);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    return null;
                }
            }
        }
    }

    private boolean canExecute(Task task) {
        if (task.getDependencies() == null || task.getDependencies().isEmpty()) {
            return true;
        }
        return task.getDependencies().stream()
                .allMatch(dep -> {
                    Task depTask = taskMap.get(dep.getId());
                    return depTask != null && depTask.getStatus() == Task.TaskStatus.COMPLETED;
                });
    }

    public void completeTask(String taskId, Object result) {
        Task task = taskMap.get(taskId);
        if (task != null) {
            task.setStatus(Task.TaskStatus.COMPLETED);
            task.setResult(result);
            task.setCompletedAt(System.currentTimeMillis());
            log.info("Completed task: {} in {}ms", task.getName(), 
                    task.getCompletedAt() - task.getStartedAt());
        }
    }

    public void failTask(String taskId, String error) {
        Task task = taskMap.get(taskId);
        if (task != null) {
            task.setStatus(Task.TaskStatus.FAILED);
            task.setError(error);
            task.setCompletedAt(System.currentTimeMillis());
            log.error("Failed task: {}: {}", task.getName(), error);
        }
    }

    public Task getTask(String taskId) {
        return taskMap.get(taskId);
    }

    public List<Task> getTasksByStatus(Task.TaskStatus status) {
        return taskMap.values().stream()
                .filter(t -> t.getStatus() == status)
                .collect(Collectors.toList());
    }

    public List<Task> getAllTasks() {
        return new ArrayList<>(taskMap.values());
    }

    public void cancelTask(String taskId) {
        Task task = taskMap.get(taskId);
        if (task != null && task.getStatus() == Task.TaskStatus.PENDING) {
            task.setStatus(Task.TaskStatus.CANCELLED);
            log.info("Cancelled task: {}", task.getName());
        }
    }

    public void clearCompletedTasks() {
        List<String> toRemove = taskMap.values().stream()
                .filter(t -> t.getStatus() == Task.TaskStatus.COMPLETED || 
                           t.getStatus() == Task.TaskStatus.CANCELLED ||
                           t.getStatus() == Task.TaskStatus.FAILED)
                .map(Task::getId)
                .collect(Collectors.toList());
        toRemove.forEach(taskMap::remove);
    }
}
