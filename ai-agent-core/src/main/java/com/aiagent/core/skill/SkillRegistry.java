package com.aiagent.core.skill;

import lombok.extern.slf4j.Slf4j;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Slf4j
public class SkillRegistry {
    private final Map<String, Skill> skills = new ConcurrentHashMap<>();
    private final Map<String, SkillExecutor> executors = new ConcurrentHashMap<>();

    public void registerSkill(Skill skill) {
        skills.put(skill.getId(), skill);
        log.info("Registered skill: {}", skill.getId());
    }

    public void registerExecutor(SkillExecutor executor) {
        executors.put(executor.getType(), executor);
        log.info("Registered executor: {}", executor.getType());
    }

    public Skill getSkill(String id) {
        return skills.get(id);
    }

    public List<Skill> getAllSkills() {
        return new ArrayList<>(skills.values());
    }

    public List<Skill> getSkillsByCategory(String category) {
        return skills.values().stream()
                .filter(s -> category.equals(s.getCategory()))
                .toList();
    }

    public SkillExecutor getExecutor(String type) {
        return executors.get(type);
    }

    public List<SkillExecutor> getAllExecutors() {
        return new ArrayList<>(executors.values());
    }

    public void removeSkill(String id) {
        skills.remove(id);
        log.info("Removed skill: {}", id);
    }

    public void clear() {
        skills.clear();
        executors.clear();
        log.info("Cleared all skills and executors");
    }
}
