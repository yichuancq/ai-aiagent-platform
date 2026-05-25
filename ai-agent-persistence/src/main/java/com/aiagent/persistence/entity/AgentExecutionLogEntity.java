package com.aiagent.persistence.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@TableName("agent_execution_log")
public class AgentExecutionLogEntity {

    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    @TableField("agent_id")
    private String agentId;

    @TableField("session_id")
    private String sessionId;

    @TableField("user_query")
    private String userQuery;

    @TableField("final_answer")
    private String finalAnswer;

    @TableField("success")
    private Boolean success;

    @TableField("duration_ms")
    private Long durationMs;

    @TableField("token_usage")
    private String tokenUsage;

    @TableField("cost_amount")
    private Double costAmount;

    @TableField("execution_trace")
    private String executionTrace;

    @TableField("decision_steps")
    private String decisionSteps;

    @TableField(value = "created_time", fill = FieldFill.INSERT)
    private LocalDateTime createdTime;

    @TableField(value = "updated_time", fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updatedTime;
}
