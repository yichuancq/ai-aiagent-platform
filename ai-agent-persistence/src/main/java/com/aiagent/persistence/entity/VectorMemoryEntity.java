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
@TableName("vector_memory")
public class VectorMemoryEntity {

    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    @TableField("memory_id")
    private String memoryId;

    @TableField("agent_id")
    private String agentId;

    @TableField("session_id")
    private String sessionId;

    @TableField("content")
    private String content;

    @TableField("embedding")
    private String embedding;

    @TableField("memory_type")
    private String memoryType;

    @TableField("importance")
    private Double importance;

    @TableField("keywords")
    private String keywords;

    @TableField("metadata")
    private String metadata;

    @TableField(value = "created_time", fill = FieldFill.INSERT)
    private LocalDateTime createdTime;

    @TableField(value = "updated_time", fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updatedTime;
}
