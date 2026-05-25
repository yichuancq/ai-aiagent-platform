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
@TableName("decision_log")
public class DecisionLogEntity {

    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    @TableField("agent_id")
    private String agentId;

    @TableField("session_id")
    private String sessionId;

    @TableField("step")
    private String step;

    @TableField("status")
    private String status;

    @TableField("reasoning")
    private String reasoning;

    @TableField("action")
    private String action;

    @TableField("tool_name")
    private String toolName;

    @TableField("duration_ms")
    private Long durationMs;

    @TableField("step_index")
    private Integer stepIndex;

    @TableField(value = "created_time", fill = FieldFill.INSERT)
    private LocalDateTime createdTime;
}
