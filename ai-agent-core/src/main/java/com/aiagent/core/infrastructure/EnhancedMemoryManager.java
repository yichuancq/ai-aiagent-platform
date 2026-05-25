package com.aiagent.core.infrastructure;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

@Slf4j
public class EnhancedMemoryManager {
    
    private final Map<String, SessionMemory> sessions;
    private final int maxShortTermMemory;
    private final int maxLongTermMemory;
    
    public EnhancedMemoryManager() {
        this(100, 1000);
    }
    
    public EnhancedMemoryManager(int maxShortTermMemory, int maxLongTermMemory) {
        this.sessions = new ConcurrentHashMap<>();
        this.maxShortTermMemory = maxShortTermMemory;
        this.maxLongTermMemory = maxLongTermMemory;
    }
    
    public SessionMemory getOrCreateSession(String sessionId) {
        return sessions.computeIfAbsent(sessionId, SessionMemory::new);
    }
    
    public void addShortTermMemory(String sessionId, MemoryItem item) {
        SessionMemory session = getOrCreateSession(sessionId);
        session.addShortTermMemory(item);
        
        if (session.getShortTermMemory().size() > maxShortTermMemory) {
            evictOldestShortTerm(session);
        }
    }
    
    public void addLongTermMemory(String sessionId, MemoryItem item) {
        SessionMemory session = getOrCreateSession(sessionId);
        session.addLongTermMemory(item);
        
        if (session.getLongTermMemory().size() > maxLongTermMemory) {
            evictLeastImportantLongTerm(session);
        }
    }
    
    private void evictOldestShortTerm(SessionMemory session) {
        if (!session.getShortTermMemory().isEmpty()) {
            MemoryItem oldest = session.getShortTermMemory().stream()
                    .min(Comparator.comparing(MemoryItem::getTimestamp))
                    .orElse(null);
            
            if (oldest != null) {
                session.getShortTermMemory().remove(oldest);
                log.debug("Evicted oldest short-term memory: {}", oldest.getId());
            }
        }
    }
    
    private void evictLeastImportantLongTerm(SessionMemory session) {
        if (!session.getLongTermMemory().isEmpty()) {
            MemoryItem leastImportant = session.getLongTermMemory().stream()
                    .min(Comparator.comparing(MemoryItem::getImportance)
                            .thenComparing(MemoryItem::getTimestamp))
                    .orElse(null);
            
            if (leastImportant != null) {
                session.getLongTermMemory().remove(leastImportant);
                log.debug("Evicted least important long-term memory: {}", leastImportant.getId());
            }
        }
    }
    
    public List<MemoryItem> recallShortTerm(String sessionId, String query, int limit) {
        SessionMemory session = sessions.get(sessionId);
        if (session == null) {
            return new ArrayList<>();
        }
        
        return session.getShortTermMemory().stream()
                .filter(item -> matchesQuery(item, query))
                .sorted(Comparator.comparing(MemoryItem::getTimestamp).reversed())
                .limit(limit)
                .collect(Collectors.toList());
    }
    
    public List<MemoryItem> recallLongTerm(String sessionId, String query, int limit) {
        SessionMemory session = sessions.get(sessionId);
        if (session == null) {
            return new ArrayList<>();
        }
        
        return session.getLongTermMemory().stream()
                .filter(item -> matchesQuery(item, query))
                .sorted(Comparator.comparing(MemoryItem::getImportance).reversed()
                        .thenComparing(MemoryItem::getTimestamp).reversed())
                .limit(limit)
                .collect(Collectors.toList());
    }
    
    public List<MemoryItem> recallAll(String sessionId, String query, int limit) {
        List<MemoryItem> shortTerm = recallShortTerm(sessionId, query, limit / 2);
        List<MemoryItem> longTerm = recallLongTerm(sessionId, query, limit / 2);
        
        List<MemoryItem> all = new ArrayList<>();
        all.addAll(shortTerm);
        all.addAll(longTerm);
        
        return all.stream()
                .sorted(Comparator.comparing(MemoryItem::getImportance).reversed()
                        .thenComparing(MemoryItem::getTimestamp).reversed())
                .limit(limit)
                .collect(Collectors.toList());
    }
    
    private boolean matchesQuery(MemoryItem item, String query) {
        if (query == null || query.isEmpty()) {
            return true;
        }
        
        String lowerQuery = query.toLowerCase();
        String content = item.getContent() != null ? item.getContent().toLowerCase() : "";
        String type = item.getType() != null ? item.getType().toLowerCase() : "";
        
        return content.contains(lowerQuery) || type.contains(lowerQuery);
    }
    
    public void promoteToLongTerm(String sessionId, String memoryId) {
        SessionMemory session = sessions.get(sessionId);
        if (session == null) {
            return;
        }
        
        MemoryItem item = session.getShortTermMemory().stream()
                .filter(m -> m.getId().equals(memoryId))
                .findFirst()
                .orElse(null);
        
        if (item != null) {
            session.getShortTermMemory().remove(item);
            item.setImportance(Math.min(1.0, item.getImportance() + 0.3));
            session.addLongTermMemory(item);
            log.info("Promoted memory {} to long-term", memoryId);
        }
    }
    
    public void updateMemoryImportance(String sessionId, String memoryId, double newImportance) {
        SessionMemory session = sessions.get(sessionId);
        if (session == null) {
            return;
        }
        
        List<MemoryItem> allMemories = new ArrayList<>();
        allMemories.addAll(session.getShortTermMemory());
        allMemories.addAll(session.getLongTermMemory());
        
        for (MemoryItem item : allMemories) {
            if (item.getId().equals(memoryId)) {
                item.setImportance(Math.max(0.0, Math.min(1.0, newImportance)));
                log.info("Updated importance of memory {} to {}", memoryId, newImportance);
                break;
            }
        }
    }
    
    public void clearSession(String sessionId) {
        sessions.remove(sessionId);
    }
    
    public void clearShortTermMemory(String sessionId) {
        SessionMemory session = sessions.get(sessionId);
        if (session != null) {
            session.getShortTermMemory().clear();
        }
    }
    
    public Map<String, Object> getSessionStats(String sessionId) {
        SessionMemory session = sessions.get(sessionId);
        if (session == null) {
            return Map.of();
        }
        
        return Map.of(
                "shortTermCount", session.getShortTermMemory().size(),
                "longTermCount", session.getLongTermMemory().size(),
                "maxShortTerm", maxShortTermMemory,
                "maxLongTerm", maxLongTermMemory
        );
    }
    
    @Data
    public static class SessionMemory {
        private final String sessionId;
        private final List<MemoryItem> shortTermMemory;
        private final List<MemoryItem> longTermMemory;
        private final long createdAt;
        
        public SessionMemory(String sessionId) {
            this.sessionId = sessionId;
            this.shortTermMemory = Collections.synchronizedList(new ArrayList<>());
            this.longTermMemory = Collections.synchronizedList(new ArrayList<>());
            this.createdAt = System.currentTimeMillis();
        }
        
        public void addShortTermMemory(MemoryItem item) {
            shortTermMemory.add(item);
        }
        
        public void addLongTermMemory(MemoryItem item) {
            longTermMemory.add(item);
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
        
        public static MemoryItem create(String type, String content) {
            return MemoryItem.builder()
                    .id(UUID.randomUUID().toString())
                    .type(type)
                    .content(content)
                    .timestamp(System.currentTimeMillis())
                    .importance(0.5)
                    .metadata(new HashMap<>())
                    .build();
        }
        
        public static MemoryItem create(String type, String content, double importance) {
            return MemoryItem.builder()
                    .id(UUID.randomUUID().toString())
                    .type(type)
                    .content(content)
                    .timestamp(System.currentTimeMillis())
                    .importance(Math.max(0.0, Math.min(1.0, importance)))
                    .metadata(new HashMap<>())
                    .build();
        }
    }
}