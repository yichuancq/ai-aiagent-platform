package com.aiagent.core.engine;

import com.aiagent.core.tool.Tool;
import lombok.extern.slf4j.Slf4j;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Slf4j
public class TaskPlanner {
    
    private static final int MAX_SUBTASKS = 10;
    
    public TaskPlan createPlan(String query, List<Tool> availableTools) {
        String planId = UUID.randomUUID().toString();
        
        TaskPlan plan = TaskPlan.builder()
                .planId(planId)
                .originalQuery(query)
                .overallGoal(extractOverallGoal(query))
                .currentTaskIndex(0)
                .isComplete(false)
                .build();
        
        List<TaskPlan.SubTask> subTasks = decomposeQuery(query, availableTools);
        plan.setSubTasks(subTasks);
        
        log.info("Created task plan with {} subtasks for query: {}", subTasks.size(), query);
        
        return plan;
    }
    
    private String extractOverallGoal(String query) {
        String lowerQuery = query.toLowerCase().trim();
        
        if (lowerQuery.contains("calculate") || lowerQuery.contains("compute")) {
            return "Perform calculation or computation";
        } else if (lowerQuery.contains("find") || lowerQuery.contains("search")) {
            return "Search and retrieve information";
        } else if (lowerQuery.contains("analyze") || lowerQuery.contains("analyze")) {
            return "Analyze the problem and provide insights";
        } else if (lowerQuery.contains("create") || lowerQuery.contains("generate")) {
            return "Create or generate something";
        } else {
            return "Answer the query to the best of my ability";
        }
    }
    
    private List<TaskPlan.SubTask> decomposeQuery(String query, List<Tool> availableTools) {
        List<TaskPlan.SubTask> tasks = new ArrayList<>();
        String lowerQuery = query.toLowerCase().trim();
        
        int taskPriority = MAX_SUBTASKS;
        
        if (needsInformationGathering(lowerQuery)) {
            tasks.add(TaskPlan.SubTask.builder()
                    .taskId(UUID.randomUUID().toString())
                    .description("Understand the query and gather information")
                    .goal("Fully understand what is being asked")
                    .type(TaskPlan.SubTask.TaskType.INFORMATION_GATHERING)
                    .status(TaskPlan.SubTask.TaskStatus.PENDING)
                    .priority(taskPriority--)
                    .build());
        }
        
        if (hasToolRequirements(lowerQuery, availableTools)) {
            tasks.add(TaskPlan.SubTask.builder()
                    .taskId(UUID.randomUUID().toString())
                    .description("Identify and select appropriate tools")
                    .goal("Find the right tools to solve the problem")
                    .type(TaskPlan.SubTask.TaskType.REASONING)
                    .status(TaskPlan.SubTask.TaskStatus.PENDING)
                    .priority(taskPriority--)
                    .build());
        }
        
        if (needsCalculation(lowerQuery)) {
            tasks.add(TaskPlan.SubTask.builder()
                    .taskId(UUID.randomUUID().toString())
                    .description("Perform necessary calculations")
                    .goal("Compute or calculate the required values")
                    .type(TaskPlan.SubTask.TaskType.COMPUTATION)
                    .status(TaskPlan.SubTask.TaskStatus.PENDING)
                    .priority(taskPriority--)
                    .build());
        }
        
        if (!availableTools.isEmpty()) {
            tasks.add(TaskPlan.SubTask.builder()
                    .taskId(UUID.randomUUID().toString())
                    .description("Execute tool calls as needed")
                    .goal("Use available tools to gather data or perform actions")
                    .type(TaskPlan.SubTask.TaskType.TOOL_CALL)
                    .status(TaskPlan.SubTask.TaskStatus.PENDING)
                    .priority(taskPriority--)
                    .build());
        }
        
        tasks.add(TaskPlan.SubTask.builder()
                .taskId(UUID.randomUUID().toString())
                .description("Synthesize results and formulate answer")
                .goal("Combine all information into a coherent answer")
                .type(TaskPlan.SubTask.TaskType.SYNTHESIS)
                .status(TaskPlan.SubTask.TaskStatus.PENDING)
                .priority(taskPriority--)
                .build());
        
        tasks.add(TaskPlan.SubTask.builder()
                .taskId(UUID.randomUUID().toString())
                .description("Verify the answer is complete and correct")
                .goal("Ensure the answer meets all requirements")
                .type(TaskPlan.SubTask.TaskType.VERIFICATION)
                .status(TaskPlan.SubTask.TaskStatus.PENDING)
                .priority(taskPriority--)
                .build());
        
        return tasks;
    }
    
    private boolean needsInformationGathering(String query) {
        return query.contains("?") || 
               query.contains("what") || 
               query.contains("how") || 
               query.contains("why") ||
               query.contains("when") ||
               query.contains("where");
    }
    
    private boolean hasToolRequirements(String query, List<Tool> tools) {
        if (tools == null || tools.isEmpty()) {
            return false;
        }
        
        for (Tool tool : tools) {
            String toolName = tool.getName().toLowerCase();
            if (query.contains(toolName)) {
                return true;
            }
        }
        
        return false;
    }
    
    private boolean needsCalculation(String query) {
        return query.contains("calculate") || 
               query.contains("compute") || 
               query.contains("math") ||
               query.contains("+") ||
               query.contains("-") ||
               query.contains("*") ||
               query.contains("/");
    }
    
    public TaskPlan updateTaskStatus(TaskPlan plan, int taskIndex, TaskPlan.SubTask.TaskStatus status, String result, String error) {
        if (taskIndex < 0 || taskIndex >= plan.getSubTasks().size()) {
            return plan;
        }
        
        TaskPlan.SubTask task = plan.getSubTasks().get(taskIndex);
        task.setStatus(status);
        
        if (status == TaskPlan.SubTask.TaskStatus.IN_PROGRESS) {
            task.setStartTime(System.currentTimeMillis());
        } else if (status == TaskPlan.SubTask.TaskStatus.COMPLETED || status == TaskPlan.SubTask.TaskStatus.FAILED) {
            task.setEndTime(System.currentTimeMillis());
        }
        
        if (result != null) {
            task.setResult(result);
        }
        
        if (error != null) {
            task.setError(error);
        }
        
        if (allTasksComplete(plan)) {
            plan.setComplete(true);
            plan.setCompletionReason("All subtasks completed");
        }
        
        return plan;
    }
    
    private boolean allTasksComplete(TaskPlan plan) {
        return plan.getSubTasks().stream()
                .allMatch(task -> task.getStatus() == TaskPlan.SubTask.TaskStatus.COMPLETED ||
                                  task.getStatus() == TaskPlan.SubTask.TaskStatus.SKIPPED);
    }
    
    public TaskPlan.SubTask getCurrentTask(TaskPlan plan) {
        if (plan.getCurrentTaskIndex() < 0 || plan.getCurrentTaskIndex() >= plan.getSubTasks().size()) {
            return null;
        }
        return plan.getSubTasks().get(plan.getCurrentTaskIndex());
    }
    
    public TaskPlan moveToNextTask(TaskPlan plan) {
        int nextIndex = plan.getCurrentTaskIndex() + 1;
        if (nextIndex < plan.getSubTasks().size()) {
            plan.setCurrentTaskIndex(nextIndex);
        }
        return plan;
    }
}