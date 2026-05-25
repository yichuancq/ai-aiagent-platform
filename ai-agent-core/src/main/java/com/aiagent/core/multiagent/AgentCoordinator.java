package com.aiagent.core.multiagent;

import lombok.extern.slf4j.Slf4j;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

@Slf4j
public class AgentCoordinator {
    private final Map<String, AgentParticipant> participants = new ConcurrentHashMap<>();
    private final List<AgentMessage> messageQueue = Collections.synchronizedList(new ArrayList<>());
    private final ExecutorService executor = Executors.newCachedThreadPool();
    private final Map<String, TaskAssignment> taskAssignments = new ConcurrentHashMap<>();

    public void registerAgent(AgentParticipant agent) {
        participants.put(agent.getId(), agent);
        log.info("Registered agent participant: {}", agent.getId());
    }

    public void unregisterAgent(String agentId) {
        participants.remove(agentId);
        log.info("Unregistered agent participant: {}", agentId);
    }

    public void sendMessage(AgentMessage message) {
        messageQueue.add(message);
        log.info("Sent message from {} to {}: {}", 
            message.getSenderId(), message.getReceiverId(), message.getType());
        processMessage(message);
    }

    private void processMessage(AgentMessage message) {
        AgentParticipant receiver = participants.get(message.getReceiverId());
        if (receiver != null) {
            executor.submit(() -> {
                try {
                    receiver.onMessage(message);
                } catch (Exception e) {
                    log.error("Error processing message", e);
                }
            });
        }
    }

    public TaskAssignment assignTask(String taskId, String agentId, String description) {
        TaskAssignment assignment = TaskAssignment.builder()
            .taskId(taskId)
            .agentId(agentId)
            .description(description)
            .status("pending")
            .assignedTime(System.currentTimeMillis())
            .build();
        taskAssignments.put(taskId, assignment);
        
        AgentParticipant agent = participants.get(agentId);
        if (agent != null) {
            agent.onTaskAssigned(assignment);
        }
        
        log.info("Assigned task {} to agent {}", taskId, agentId);
        return assignment;
    }

    public void updateTaskStatus(String taskId, String status) {
        TaskAssignment assignment = taskAssignments.get(taskId);
        if (assignment != null) {
            assignment.setStatus(status);
            if ("completed".equals(status) || "failed".equals(status)) {
                assignment.setCompletedTime(System.currentTimeMillis());
            }
            log.info("Updated task {} status to {}", taskId, status);
        }
    }

    public List<TaskAssignment> getAgentTasks(String agentId) {
        return taskAssignments.values().stream()
            .filter(ta -> agentId.equals(ta.getAgentId()))
            .toList();
    }

    public List<AgentParticipant> getAllAgents() {
        return new ArrayList<>(participants.values());
    }

    public AgentParticipant getBestAgentForTask(String taskType) {
        return participants.values().stream()
            .filter(agent -> agent.getCapabilities().contains(taskType))
            .max(Comparator.comparing(AgentParticipant::getPerformanceScore))
            .orElse(null);
    }

    public void broadcast(AgentMessage message) {
        for (AgentParticipant participant : participants.values()) {
            if (!participant.getId().equals(message.getSenderId())) {
                AgentMessage broadcastMsg = AgentMessage.builder()
                    .id(AgentMessage.createRequest(message.getSenderId(), participant.getId(), message.getContent()).getId())
                    .senderId(message.getSenderId())
                    .receiverId(participant.getId())
                    .type(message.getType())
                    .content(message.getContent())
                    .metadata(message.getMetadata())
                    .timestamp(System.currentTimeMillis())
                    .urgent(message.isUrgent())
                    .build();
                sendMessage(broadcastMsg);
            }
        }
        log.info("Broadcasted message from {} to all agents", message.getSenderId());
    }
}
