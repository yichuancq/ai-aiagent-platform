package com.aiagent.core.multiagent;

import lombok.extern.slf4j.Slf4j;

import java.util.ArrayList;

@Slf4j
public class SimpleAgentParticipant extends AgentParticipant {

    public SimpleAgentParticipant(String id, String name, String description) {
        super(id, name, description, new ArrayList<>(), 1.0, null);
    }

    @Override
    public void onMessage(AgentMessage message) {
        log.info("Agent {} received message from {}: {}", getId(), 
            message.getSenderId(), message.getContent());
    }

    @Override
    public void onTaskAssigned(TaskAssignment assignment) {
        log.info("Agent {} received task assignment: {}", getId(), assignment.getDescription());
    }
}
