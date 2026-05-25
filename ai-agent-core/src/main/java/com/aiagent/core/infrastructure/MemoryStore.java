package com.aiagent.core.infrastructure;

import com.aiagent.core.message.Message;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

@Slf4j
public class MemoryStore {

    private final ConcurrentHashMap<String, SessionMemory> sessions = new ConcurrentHashMap<>();

    public SessionMemory getOrCreateSession(String sessionId) {
        return sessions.computeIfAbsent(sessionId, SessionMemory::new);
    }

    public void addMessage(String sessionId, Message message) {
        getOrCreateSession(sessionId).addMessage(message);
    }

    public List<Message> getMessages(String sessionId) {
        return getOrCreateSession(sessionId).getMessages();
    }

    public List<Message> getRecentMessages(String sessionId, int count) {
        return getOrCreateSession(sessionId).getRecentMessages(count);
    }

    public void clearSession(String sessionId) {
        sessions.remove(sessionId);
    }

    public void setVariable(String sessionId, String key, Object value) {
        getOrCreateSession(sessionId).setVariable(key, value);
    }

    public Object getVariable(String sessionId, String key) {
        return getOrCreateSession(sessionId).getVariable(key);
    }

    public void addMemoryItem(String sessionId, MemoryItem item) {
        getOrCreateSession(sessionId).addMemoryItem(item);
    }

    public List<MemoryItem> searchMemory(String sessionId, String query, int limit) {
        return getOrCreateSession(sessionId).searchMemory(query, limit);
    }

    @Data
    public static class SessionMemory {
        private final String sessionId;
        private final List<Message> messages = Collections.synchronizedList(new ArrayList<>());
        private final Map<String, Object> variables = new ConcurrentHashMap<>();
        private final List<MemoryItem> memoryItems = Collections.synchronizedList(new ArrayList<>());
        private final long createdAt = System.currentTimeMillis();

        public SessionMemory(String sessionId) {
            this.sessionId = sessionId;
        }

        public void addMessage(Message message) {
            messages.add(message);
        }

        public List<Message> getMessages() {
            return new ArrayList<>(messages);
        }

        public List<Message> getRecentMessages(int count) {
            int start = Math.max(0, messages.size() - count);
            return new ArrayList<>(messages.subList(start, messages.size()));
        }

        public void setVariable(String key, Object value) {
            variables.put(key, value);
        }

        public Object getVariable(String key) {
            return variables.get(key);
        }

        public void addMemoryItem(MemoryItem item) {
            memoryItems.add(item);
        }

        public List<MemoryItem> searchMemory(String query, int limit) {
            // 参数验证
            if (query == null || query.isEmpty()) {
                return new ArrayList<>();
            }
            if (limit <= 0) {
                limit = 10; // 默认返回10条
            }

            // 复制列表以确保线程安全
            List<MemoryItem> copy;
            synchronized (memoryItems) {
                copy = new ArrayList<>(memoryItems);
            }

            return copy.stream()
                    .filter(item -> {
                        String content = item.getContent();
                        if (content == null) {
                            return false;
                        }
                        return content.toLowerCase().contains(query.toLowerCase());
                    })
                    .sorted((a, b) -> Long.compare(b.getTimestamp(), a.getTimestamp()))
                    .limit(limit)
                    .collect(Collectors.toList());
        }
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class MemoryItem {
        private String id;
        private String type;
        private String content;
        private Map<String, Object> metadata;
        private long timestamp;
        private double importance;

        public MemoryItem(String type, String content) {
            this.id = UUID.randomUUID().toString();
            this.type = type;
            this.content = content;
            this.timestamp = System.currentTimeMillis();
            this.importance = 0.5;
            this.metadata = new HashMap<>();
        }
    }
}
