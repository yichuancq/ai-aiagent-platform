package com.aiagent.core.skill;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;
import java.util.Map;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Skill {
    private String id;
    private String name;
    private String description;
    private String version;
    private String category;
    private List<SkillParameter> parameters;
    private List<String> tags;
    private Map<String, Object> metadata;
    private boolean enabled;
    private long createdTime;
    private long updatedTime;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class SkillParameter {
        private String name;
        private String type;
        private boolean required;
        private String description;
        private Object defaultValue;
    }
}
