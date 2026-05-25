package com.aiagent.persistence.service;

import com.aiagent.core.infrastructure.DecisionLog;
import com.aiagent.persistence.entity.AgentExecutionLogEntity;
import com.aiagent.persistence.entity.DecisionLogEntity;
import com.aiagent.persistence.entity.ToolCallLogEntity;
import com.aiagent.persistence.entity.VectorMemoryEntity;
import com.aiagent.persistence.mapper.AgentExecutionLogMapper;
import com.aiagent.persistence.mapper.DecisionLogMapper;
import com.aiagent.persistence.mapper.ToolCallLogMapper;
import com.aiagent.persistence.mapper.VectorMemoryMapper;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;

@Slf4j
@Service
public class AgentPersistenceService {

    private final AgentExecutionLogMapper agentExecutionLogMapper;
    private final ToolCallLogMapper toolCallLogMapper;
    private final DecisionLogMapper decisionLogMapper;
    private final VectorMemoryMapper vectorMemoryMapper;
    private final ObjectMapper objectMapper;

    public AgentPersistenceService(AgentExecutionLogMapper agentExecutionLogMapper,
                                    ToolCallLogMapper toolCallLogMapper,
                                    DecisionLogMapper decisionLogMapper,
                                    VectorMemoryMapper vectorMemoryMapper) {
        this.agentExecutionLogMapper = agentExecutionLogMapper;
        this.toolCallLogMapper = toolCallLogMapper;
        this.decisionLogMapper = decisionLogMapper;
        this.vectorMemoryMapper = vectorMemoryMapper;
        this.objectMapper = new ObjectMapper();
    }

    public void saveExecutionLog(String agentId, String sessionId, String userQuery, 
                                  String finalAnswer, boolean success, long durationMs,
                                  String executionTrace) {
        try {
            AgentExecutionLogEntity entity = AgentExecutionLogEntity.builder()
                    .agentId(agentId)
                    .sessionId(sessionId)
                    .userQuery(userQuery)
                    .finalAnswer(finalAnswer)
                    .success(success)
                    .durationMs(durationMs)
                    .executionTrace(executionTrace)
                    .createdTime(LocalDateTime.now())
                    .updatedTime(LocalDateTime.now())
                    .build();
            agentExecutionLogMapper.insert(entity);
            log.info("Saved execution log for agent: {}, session: {}", agentId, sessionId);
        } catch (Exception e) {
            log.error("Failed to save execution log", e);
        }
    }

    public void saveToolCallLog(String agentId, String sessionId, String toolName, 
                                 String params, String result, boolean success, 
                                 String errorMessage, long durationMs) {
        try {
            ToolCallLogEntity entity = ToolCallLogEntity.builder()
                    .agentId(agentId)
                    .sessionId(sessionId)
                    .toolName(toolName)
                    .params(params)
                    .result(result)
                    .success(success)
                    .errorMessage(errorMessage)
                    .durationMs(durationMs)
                    .createdTime(LocalDateTime.now())
                    .build();
            toolCallLogMapper.insert(entity);
        } catch (Exception e) {
            log.error("Failed to save tool call log", e);
        }
    }

    public void saveDecisionLog(String agentId, String sessionId, 
                                 List<DecisionLog.DecisionEntry> entries) {
        try {
            int index = 0;
            for (DecisionLog.DecisionEntry entry : entries) {
                DecisionLogEntity entity = DecisionLogEntity.builder()
                        .agentId(agentId)
                        .sessionId(sessionId)
                        .step(entry.getStep())
                        .status(entry.getStatus() != null ? entry.getStatus().toString() : "INFO")
                        .reasoning(entry.getReasoning())
                        .action(entry.getAction())
                        .toolName(entry.getToolName())
                        .durationMs(entry.getDurationMs())
                        .stepIndex(index++)
                        .createdTime(LocalDateTime.now())
                        .build();
                decisionLogMapper.insert(entity);
            }
        } catch (Exception e) {
            log.error("Failed to save decision log", e);
        }
    }

    public void saveVectorMemory(String memoryId, String agentId, String sessionId, 
                                 String content, String memoryType, double importance) {
        try {
            VectorMemoryEntity entity = VectorMemoryEntity.builder()
                    .memoryId(memoryId)
                    .agentId(agentId)
                    .sessionId(sessionId)
                    .content(content)
                    .memoryType(memoryType)
                    .importance(importance)
                    .createdTime(LocalDateTime.now())
                    .updatedTime(LocalDateTime.now())
                    .build();
            vectorMemoryMapper.insert(entity);
            log.info("Saved vector memory for agent: {}, type: {}", agentId, memoryType);
        } catch (Exception e) {
            log.error("Failed to save vector memory", e);
        }
    }

    public List<AgentExecutionLogEntity> getExecutionLogs(String agentId, int limit) {
        return agentExecutionLogMapper.selectList(
                new LambdaQueryWrapper<AgentExecutionLogEntity>()
                        .eq(AgentExecutionLogEntity::getAgentId, agentId)
                        .orderByDesc(AgentExecutionLogEntity::getCreatedTime)
                        .last("LIMIT " + limit)
        );
    }

    public List<DecisionLogEntity> getDecisionLogs(String sessionId, int limit) {
        return decisionLogMapper.selectList(
                new LambdaQueryWrapper<DecisionLogEntity>()
                        .eq(DecisionLogEntity::getSessionId, sessionId)
                        .orderByAsc(DecisionLogEntity::getStepIndex)
                        .last("LIMIT " + limit)
        );
    }
}
