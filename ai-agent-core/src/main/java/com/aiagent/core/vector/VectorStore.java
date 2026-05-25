package com.aiagent.core.vector;

import java.util.List;
import java.util.Map;

public interface VectorStore {

    void addMemory(String memoryId, String content, double[] embedding, Map<String, Object> metadata);

    List<VectorSearchResult> searchSimilar(String query, int topK);

    List<VectorSearchResult> searchBySession(String sessionId, int limit);

    void deleteMemory(String memoryId);

    void clearAll();
}
