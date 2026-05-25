package com.aiagent.web.controller;

import com.aiagent.core.agent.AgentContext;
import com.aiagent.core.engine.AgentBrain;
import com.aiagent.core.infrastructure.AgentConfig;
import com.aiagent.core.infrastructure.EnhancedAgentMonitor;
import com.aiagent.core.security.PermissionManager;
import com.aiagent.core.security.PermissionMode;
import com.aiagent.core.tool.Tool;
import com.aiagent.core.tool.ToolHookRegistry;
import com.aiagent.persistence.entity.AgentExecutionLogEntity;
import com.aiagent.persistence.entity.DecisionLogEntity;
import com.aiagent.persistence.service.AgentPersistenceService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

@Slf4j
@Controller
public class AgentController {

    private final Map<String, AgentBrain> agentRegistry = new ConcurrentHashMap<>();
    private final EnhancedAgentMonitor monitor = new EnhancedAgentMonitor();
    private final PermissionManager permissionManager = new PermissionManager(PermissionMode.AUTO);
    private final AgentPersistenceService persistenceService;

    public AgentController(AgentPersistenceService persistenceService) {
        this.persistenceService = persistenceService;
    }

    @GetMapping("/")
    public String index() {
        return "redirect:/dashboard";
    }

    @GetMapping("/dashboard")
    public String dashboard(Model model) {
        model.addAttribute("agentCount", agentRegistry.size());
        return "dashboard";
    }

    @GetMapping("/chat")
    public String chatPage(Model model) {
        return "chat";
    }

    @GetMapping("/logs")
    public String logsPage(Model model, @RequestParam(required = false) String agentId) {
        if (agentId != null) {
            List<AgentExecutionLogEntity> logs = persistenceService.getExecutionLogs(agentId, 50);
            model.addAttribute("logs", logs);
        }
        model.addAttribute("agentId", agentId);
        return "logs";
    }

    @GetMapping("/decisions")
    public String decisionsPage(Model model, @RequestParam(required = false) String sessionId) {
        if (sessionId != null) {
            List<DecisionLogEntity> logs = persistenceService.getDecisionLogs(sessionId, 100);
            model.addAttribute("decisions", logs);
        }
        model.addAttribute("sessionId", sessionId);
        return "decisions";
    }

    @GetMapping("/agents")
    public String agentsPage(Model model) {
        model.addAttribute("agents", agentRegistry.keySet());
        return "agents";
    }

    @PostMapping("/api/agent/create")
    @ResponseBody
    public Map<String, Object> createAgent(@RequestBody Map<String, Object> request) {
        try {
            String agentId = (String) request.getOrDefault("agentId", UUID.randomUUID().toString());
            
            if (agentRegistry.containsKey(agentId)) {
                return Map.of("success", false, "message", "Agent already exists");
            }

            AgentConfig config = AgentConfig.builder()
                    .agentName((String) request.getOrDefault("agentName", "Agent-" + agentId))
                    .model((String) request.getOrDefault("model", "gpt-4"))
                    .temperature(0.7)
                    .maxTokens(2000)
                    .enableMemory(true)
                    .enableTools(true)
                    .build();

            Map<String, Tool> tools = new HashMap<>();
            AgentBrain brain = AgentBrain.builder()
                    .agentId(agentId)
                    .config(config)
                    .llmProvider(null)
                    .tools(tools)
                    .memoryStore(null)
                    .monitor(monitor.getBasicMonitor())
                    .enhancedMonitor(monitor)
                    .toolHookRegistry(new ToolHookRegistry())
                    .permissionManager(permissionManager)
                    .build();

            agentRegistry.put(agentId, brain);
            log.info("Created agent: {}", agentId);

            return Map.of(
                    "success", true,
                    "agentId", agentId,
                    "message", "Agent created successfully"
            );
        } catch (Exception e) {
            log.error("Failed to create agent", e);
            return Map.of("success", false, "message", e.getMessage());
        }
    }

    @PostMapping("/api/agent/chat")
    @ResponseBody
    public Map<String, Object> chat(@RequestBody Map<String, Object> request) {
        try {
            String agentId = (String) request.getOrDefault("agentId", agentRegistry.keySet().stream().findFirst().orElse(null));
            String query = (String) request.get("query");
            String sessionId = (String) request.getOrDefault("sessionId", UUID.randomUUID().toString());

            if (agentId == null) {
                return Map.of("success", false, "message", "No agent available");
            }

            AgentBrain brain = agentRegistry.get(agentId);
            if (brain == null) {
                return Map.of("success", false, "message", "Agent not found");
            }

            AgentContext context = AgentContext.builder()
                    .sessionId(sessionId)
                    .build();

            long startTime = System.currentTimeMillis();
            AgentBrain.BrainExecutionResult result = brain.execute(query, context);
            long duration = System.currentTimeMillis() - startTime;

            persistenceService.saveExecutionLog(agentId, sessionId, query, 
                    result.getFinalAnswer(), result.isSuccess(), duration, null);

            return Map.of(
                    "success", true,
                    "answer", result.getFinalAnswer(),
                    "success", result.isSuccess(),
                    "sessionId", sessionId
            );
        } catch (Exception e) {
            log.error("Chat failed", e);
            return Map.of("success", false, "message", e.getMessage());
        }
    }

    @GetMapping("/api/agents")
    @ResponseBody
    public Map<String, Object> listAgents() {
        return Map.of(
                "success", true,
                "agents", agentRegistry.keySet()
        );
    }
}
