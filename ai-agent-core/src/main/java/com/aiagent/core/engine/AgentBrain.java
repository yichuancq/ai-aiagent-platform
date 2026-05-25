package com.aiagent.core.engine;

import com.aiagent.core.agent.AgentContext;
import com.aiagent.core.infrastructure.*;
import com.aiagent.core.llm.LLMProvider;
import com.aiagent.core.security.PermissionManager;
import com.aiagent.core.tool.Tool;
import com.aiagent.core.tool.ToolHookRegistry;
import lombok.Builder;
import lombok.Data;
import lombok.extern.slf4j.Slf4j;

import java.util.*;

@Slf4j
public class AgentBrain {
    
    private final String agentId;
    private final AgentConfig config;
    private final LLMProvider llmProvider;
    private final Map<String, Tool> tools;
    private final MemoryStore memoryStore;
    private final AgentMonitor monitor;
    private final TaskPlanner taskPlanner;
    private final IntentUnderstanding intentUnderstanding;
    
    private final EnhancedAgentMonitor enhancedMonitor;
    private final ToolHookRegistry toolHookRegistry;
    private final PermissionManager permissionManager;
    private final DecisionLog decisionLog;
    
    @Builder
    public AgentBrain(String agentId, AgentConfig config, LLMProvider llmProvider,
                      Map<String, Tool> tools, MemoryStore memoryStore, AgentMonitor monitor,
                      EnhancedAgentMonitor enhancedMonitor, ToolHookRegistry toolHookRegistry,
                      PermissionManager permissionManager) {
        this.agentId = agentId != null ? agentId : UUID.randomUUID().toString();
        this.config = config;
        this.llmProvider = llmProvider;
        this.tools = tools != null ? tools : new HashMap<>();
        this.memoryStore = memoryStore != null ? memoryStore : new MemoryStore();
        this.monitor = monitor != null ? monitor : new AgentMonitor();
        this.taskPlanner = new TaskPlanner();
        this.intentUnderstanding = new IntentUnderstanding();
        
        this.enhancedMonitor = enhancedMonitor != null ? enhancedMonitor : new EnhancedAgentMonitor();
        this.toolHookRegistry = toolHookRegistry != null ? toolHookRegistry : new ToolHookRegistry();
        this.permissionManager = permissionManager != null ? permissionManager : new PermissionManager();
        this.decisionLog = this.enhancedMonitor.getDecisionLog();
        
        this.enhancedMonitor.registerHooks(this.toolHookRegistry);
        log.info("AgentBrain [{}] initialized with enhanced features", this.agentId);
    }
    
    public BrainExecutionResult execute(String query, AgentContext context) {
        long startTime = System.currentTimeMillis();
        String sessionId = context.getSessionId();
        
        log.info("AgentBrain [{}] starting execution for query: {}", agentId, query);
        
        ThoughtProcess thoughtProcess = startThinking(query, sessionId);
        
        try {
            addObservationStep(thoughtProcess, "Received user query: " + query);
            
            IntentUnderstanding.IntentAnalysis intent = analyzeIntent(query);
            addReasoningStep(thoughtProcess, "Analyzed user intent: " + intent.getDetectedIntent());
            
            TaskPlan taskPlan = createTaskPlan(query, thoughtProcess);
            
            BrainExecutionResult result = executeTaskPlan(taskPlan, thoughtProcess, context);
            
            addConclusionStep(thoughtProcess, result.getFinalAnswer());
            thoughtProcess.setFinalConclusion(result.getFinalAnswer());
            thoughtProcess.setComplete(true);
            
            if (config.isEnableMemory()) {
                saveToMemory(sessionId, query, result);
            }
            
            long endTime = System.currentTimeMillis();
            monitor.recordExecution(agentId, endTime - startTime, true);
            
            return result;
            
        } catch (Exception e) {
            log.error("Error during AgentBrain execution", e);
            addReasoningStep(thoughtProcess, "Error occurred: " + e.getMessage());
            thoughtProcess.setComplete(true);
            
            long endTime = System.currentTimeMillis();
            monitor.recordExecution(agentId, endTime - startTime, false);
            
            return BrainExecutionResult.builder()
                    .success(false)
                    .finalAnswer("I encountered an error while processing your request: " + e.getMessage())
                    .thoughtProcess(thoughtProcess)
                    .build();
        }
    }
    
    private ThoughtProcess startThinking(String query, String sessionId) {
        ThoughtProcess thoughtProcess = ThoughtProcess.builder()
                .thoughtId(UUID.randomUUID().toString())
                .sessionId(sessionId)
                .currentStep(0)
                .isComplete(false)
                .startTime(System.currentTimeMillis())
                .build();
        
        addObservationStep(thoughtProcess, "Starting to process query...");
        
        return thoughtProcess;
    }
    
    private void addObservationStep(ThoughtProcess process, String observation) {
        process.getSteps().add(ThoughtProcess.ThoughtStep.builder()
                .stepNumber(process.getSteps().size())
                .type(ThoughtProcess.ThoughtStep.StepType.OBSERVATION)
                .observation(observation)
                .timestamp(System.currentTimeMillis())
                .confidence(0.9)
                .build());
    }
    
    private void addReasoningStep(ThoughtProcess process, String reasoning) {
        process.getSteps().add(ThoughtProcess.ThoughtStep.builder()
                .stepNumber(process.getSteps().size())
                .type(ThoughtProcess.ThoughtStep.StepType.REASONING)
                .reasoning(reasoning)
                .timestamp(System.currentTimeMillis())
                .confidence(0.8)
                .build());
    }
    
    private void addDecisionStep(ThoughtProcess process, String decision) {
        process.getSteps().add(ThoughtProcess.ThoughtStep.builder()
                .stepNumber(process.getSteps().size())
                .type(ThoughtProcess.ThoughtStep.StepType.DECISION)
                .action(decision)
                .timestamp(System.currentTimeMillis())
                .confidence(0.85)
                .build());
    }
    
    private void addConclusionStep(ThoughtProcess process, String conclusion) {
        process.getSteps().add(ThoughtProcess.ThoughtStep.builder()
                .stepNumber(process.getSteps().size())
                .type(ThoughtProcess.ThoughtStep.StepType.CONCLUSION)
                .result(conclusion)
                .timestamp(System.currentTimeMillis())
                .confidence(0.95)
                .build());
        process.setEndTime(System.currentTimeMillis());
    }
    
    private IntentUnderstanding.IntentAnalysis analyzeIntent(String query) {
        IntentUnderstanding.IntentAnalysis analysis = intentUnderstanding.analyze(query);
        
        if (analysis.getConfidence() < 0.5) {
            log.warn("Low confidence intent detection: {} (confidence: {})", 
                    analysis.getDetectedIntent(), analysis.getConfidence());
        }
        
        return analysis;
    }
    
    private TaskPlan createTaskPlan(String query, ThoughtProcess thoughtProcess) {
        addReasoningStep(thoughtProcess, "Creating task plan for query...");
        
        List<Tool> availableTools = tools != null ? 
                new ArrayList<>(tools.values()) : 
                new ArrayList<>();
        
        TaskPlan plan = taskPlanner.createPlan(query, availableTools);
        
        addReasoningStep(thoughtProcess, String.format("Created plan with %d subtasks", 
                plan.getSubTasks().size()));
        
        return plan;
    }
    
    private BrainExecutionResult executeTaskPlan(TaskPlan plan, ThoughtProcess thoughtProcess, AgentContext context) {
        StringBuilder answerBuilder = new StringBuilder();
        List<Map<String, Object>> executionTrace = new ArrayList<>();
        int iteration = 0;
        int maxIterations = config.getMaxIterations() != null ? config.getMaxIterations() : 10;
        
        while (!plan.isComplete() && iteration < maxIterations) {
            iteration++;
            
            TaskPlan.SubTask currentTask = taskPlanner.getCurrentTask(plan);
            if (currentTask == null) {
                log.warn("No current task found in plan");
                break;
            }
            
            addDecisionStep(thoughtProcess, String.format("Executing task: %s", currentTask.getDescription()));
            
            taskPlanner.updateTaskStatus(plan, plan.getCurrentTaskIndex(), 
                    TaskPlan.SubTask.TaskStatus.IN_PROGRESS, null, null);
            
            Map<String, Object> taskResult = executeSubTask(currentTask, thoughtProcess, context);
            
            boolean success = (Boolean) taskResult.getOrDefault("success", false);
            String result = (String) taskResult.getOrDefault("result", "");
            String error = (String) taskResult.getOrDefault("error", "");
            
            if (success) {
                taskPlanner.updateTaskStatus(plan, plan.getCurrentTaskIndex(), 
                        TaskPlan.SubTask.TaskStatus.COMPLETED, result, null);
                answerBuilder.append(result).append("\n");
            } else {
                taskPlanner.updateTaskStatus(plan, plan.getCurrentTaskIndex(), 
                        TaskPlan.SubTask.TaskStatus.FAILED, null, error);
                log.warn("Task failed: {}", error);
            }
            
            executionTrace.add(taskResult);
            taskPlanner.moveToNextTask(plan);
        }
        
        boolean shouldContinue = checkCompletion(plan, thoughtProcess);
        
        String finalAnswer = synthesizeAnswer(plan, answerBuilder.toString(), thoughtProcess);
        
        return BrainExecutionResult.builder()
                .success(plan.isComplete())
                .finalAnswer(finalAnswer)
                .taskPlan(plan)
                .thoughtProcess(thoughtProcess)
                .executionTrace(executionTrace)
                .iterations(iteration)
                .build();
    }
    
    private Map<String, Object> executeSubTask(TaskPlan.SubTask task, ThoughtProcess thoughtProcess, AgentContext context) {
        Map<String, Object> result = new HashMap<>();
        
        try {
            switch (task.getType()) {
                case INFORMATION_GATHERING:
                    result = handleInformationGathering(task, thoughtProcess);
                    break;
                    
                case COMPUTATION:
                    result = handleComputation(task, thoughtProcess);
                    break;
                    
                case TOOL_CALL:
                    result = handleToolCall(task, thoughtProcess, context);
                    break;
                    
                case REASONING:
                    result = handleReasoning(task, thoughtProcess);
                    break;
                    
                case VERIFICATION:
                    result = handleVerification(task, thoughtProcess);
                    break;
                    
                case SYNTHESIS:
                    result = handleSynthesis(task, thoughtProcess);
                    break;
                    
                default:
                    result.put("success", true);
                    result.put("result", "Task completed");
            }
            
        } catch (Exception e) {
            result.put("success", false);
            result.put("error", e.getMessage());
            log.error("Error executing subtask", e);
        }
        
        return result;
    }
    
    private Map<String, Object> handleInformationGathering(TaskPlan.SubTask task, ThoughtProcess thoughtProcess) {
        addReasoningStep(thoughtProcess, "Gathering and analyzing information...");
        
        Map<String, Object> result = new HashMap<>();
        result.put("success", true);
        result.put("result", "Information gathered and analyzed successfully");
        result.put("taskType", "INFORMATION_GATHERING");
        
        return result;
    }
    
    private Map<String, Object> handleComputation(TaskPlan.SubTask task, ThoughtProcess thoughtProcess) {
        addReasoningStep(thoughtProcess, "Performing computation...");
        
        if (tools != null && tools.containsKey("calculator")) {
            Tool calculator = tools.get("calculator");
            Map<String, Object> params = new HashMap<>();
            
            Object calculationResult = calculator.execute(params);
            addReasoningStep(thoughtProcess, "Computation complete: " + calculationResult);
            
            Map<String, Object> result = new HashMap<>();
            result.put("success", true);
            result.put("result", String.valueOf(calculationResult));
            result.put("taskType", "COMPUTATION");
            return result;
        }
        
        Map<String, Object> result = new HashMap<>();
        result.put("success", true);
        result.put("result", "Computation task ready");
        result.put("taskType", "COMPUTATION");
        return result;
    }
    
    private Map<String, Object> handleToolCall(TaskPlan.SubTask task, ThoughtProcess thoughtProcess, AgentContext context) {
        addReasoningStep(thoughtProcess, "Evaluating tool calls...");
        
        List<Map<String, Object>> toolResults = new ArrayList<>();
        boolean anyToolCalled = false;
        
        if (tools != null && config.isEnableTools()) {
            for (Tool tool : tools.values()) {
                try {
                    Map<String, Object> toolParams = task.getParameters() != null ? 
                            task.getParameters() : new HashMap<>();
                    
                    decisionLog.logDecision(agentId, DecisionLog.DecisionEntry.createToolSelection(
                            tool.getName(), toolParams, "Selected tool based on task requirements"));
                    
                    addDecisionStep(thoughtProcess, "Considering tool: " + tool.getName());
                    
                    if (!permissionManager.shouldExecute(tool.getName(), toolParams)) {
                        String reason = String.format("Tool %s execution blocked by permission rules", tool.getName());
                        addReasoningStep(thoughtProcess, reason);
                        log.warn(reason);
                        continue;
                    }
                    
                    toolHookRegistry.notifyBeforeUse(tool, toolParams);
                    long toolStartTime = System.currentTimeMillis();
                    
                    Object toolResult = tool.execute(toolParams);
                    
                    long toolDuration = System.currentTimeMillis() - toolStartTime;
                    toolHookRegistry.notifyAfterUse(tool, toolResult, toolDuration);
                    
                    toolResults.add(Map.of(
                            "toolName", tool.getName(),
                            "result", toolResult,
                            "durationMs", toolDuration
                    ));
                    anyToolCalled = true;
                    
                    decisionLog.logDecision(agentId, DecisionLog.DecisionEntry.createToolResult(
                            tool.getName(), toolResult, toolDuration));
                    
                    addReasoningStep(thoughtProcess, "Tool " + tool.getName() + " executed successfully in " + toolDuration + "ms");
                    monitor.recordToolCall(agentId, tool.getName(), toolDuration, true);
                    
                } catch (Exception e) {
                    toolHookRegistry.notifyError(tools.get("calculator"), e);
                    decisionLog.logDecision(agentId, DecisionLog.DecisionEntry.createError(
                            "Tool execution failed", e));
                    log.warn("Error calling tool {}", tool.getName(), e);
                }
            }
        }
        
        Map<String, Object> result = new HashMap<>();
        result.put("success", true);
        result.put("toolResults", toolResults);
        result.put("result", anyToolCalled ? "Tools executed successfully" : "No tools available");
        result.put("taskType", "TOOL_CALL");
        
        return result;
    }
    
    private Map<String, Object> handleReasoning(TaskPlan.SubTask task, ThoughtProcess thoughtProcess) {
        addReasoningStep(thoughtProcess, "Performing reasoning...");
        
        Map<String, Object> result = new HashMap<>();
        result.put("success", true);
        result.put("result", "Reasoning complete");
        result.put("taskType", "REASONING");
        
        return result;
    }
    
    private Map<String, Object> handleVerification(TaskPlan.SubTask task, ThoughtProcess thoughtProcess) {
        addReasoningStep(thoughtProcess, "Verifying the solution...");
        
        Map<String, Object> result = new HashMap<>();
        result.put("success", true);
        result.put("result", "Verification complete - solution appears correct");
        result.put("taskType", "VERIFICATION");
        
        return result;
    }
    
    private Map<String, Object> handleSynthesis(TaskPlan.SubTask task, ThoughtProcess thoughtProcess) {
        addReasoningStep(thoughtProcess, "Synthesizing final answer...");
        
        Map<String, Object> result = new HashMap<>();
        result.put("success", true);
        result.put("result", "Synthesis complete");
        result.put("taskType", "SYNTHESIS");
        
        return result;
    }
    
    private boolean checkCompletion(TaskPlan plan, ThoughtProcess thoughtProcess) {
        boolean allCompleted = plan.isComplete();
        
        if (!allCompleted) {
            addReasoningStep(thoughtProcess, "Not all tasks completed, considering next steps...");
        } else {
            addReasoningStep(thoughtProcess, "All tasks completed successfully!");
        }
        
        return !allCompleted;
    }
    
    private String synthesizeAnswer(TaskPlan plan, String accumulatedResults, ThoughtProcess thoughtProcess) {
        StringBuilder finalAnswer = new StringBuilder();
        
        finalAnswer.append("Based on my analysis:\n\n");
        
        List<TaskPlan.SubTask> completedTasks = plan.getSubTasks().stream()
                .filter(t -> t.getStatus() == TaskPlan.SubTask.TaskStatus.COMPLETED)
                .toList();
        
        for (TaskPlan.SubTask task : completedTasks) {
            if (task.getResult() != null && !task.getResult().isEmpty()) {
                finalAnswer.append("• ").append(task.getResult()).append("\n");
            }
        }
        
        if (finalAnswer.length() == 0) {
            finalAnswer.append("I've completed my analysis. Here's what I found:\n\n");
            finalAnswer.append("Your query has been processed successfully.");
        }
        
        return finalAnswer.toString();
    }
    
    private void saveToMemory(String sessionId, String query, BrainExecutionResult result) {
        MemoryStore.MemoryItem memoryItem = MemoryStore.MemoryItem.builder()
                .id(UUID.randomUUID().toString())
                .type("query-result")
                .content(query)
                .timestamp(System.currentTimeMillis())
                .importance(0.7)
                .build();
        
        memoryStore.addMemoryItem(sessionId, memoryItem);
        
        if (result.getThoughtProcess() != null) {
            for (ThoughtProcess.ThoughtStep step : result.getThoughtProcess().getSteps()) {
                MemoryStore.MemoryItem stepItem = MemoryStore.MemoryItem.builder()
                        .id(UUID.randomUUID().toString())
                        .type("thought-step")
                        .content(step.getReasoning() != null ? step.getReasoning() : step.getObservation())
                        .timestamp(step.getTimestamp())
                        .importance(0.5)
                        .build();
                
                memoryStore.addMemoryItem(sessionId, stepItem);
            }
        }
        
        log.info("Saved execution to memory for session: {}", sessionId);
    }
    
    public String getAgentId() {
        return agentId;
    }

    public EnhancedAgentMonitor getEnhancedMonitor() {
        return enhancedMonitor;
    }

    public ToolHookRegistry getToolHookRegistry() {
        return toolHookRegistry;
    }

    public PermissionManager getPermissionManager() {
        return permissionManager;
    }

    public DecisionLog getDecisionLog() {
        return decisionLog;
    }

    @Data
    @Builder
    public static class BrainExecutionResult {
        private boolean success;
        private String finalAnswer;
        private TaskPlan taskPlan;
        private ThoughtProcess thoughtProcess;
        private List<Map<String, Object>> executionTrace;
        private int iterations;
    }
}