package com.aiagent.core.vector;

import lombok.extern.slf4j.Slf4j;

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

@Slf4j
public class SimpleVectorStore implements VectorStore {

    private final Map<String, MemoryEntry> memoryMap = new ConcurrentHashMap<>();
    private final EmbeddingGenerator embeddingGenerator;

    public SimpleVectorStore(EmbeddingGenerator embeddingGenerator) {
        this.embeddingGenerator = embeddingGenerator;
    }

    public SimpleVectorStore() {
        this(new SimpleEmbeddingGenerator());
    }

    @Override
    public void addMemory(String memoryId, String content, double[] embedding, Map<String, Object> metadata) {
        double[] actualEmbedding = embedding != null ? embedding : embeddingGenerator.generateEmbedding(content);
        MemoryEntry entry = new MemoryEntry(memoryId, content, actualEmbedding, metadata);
        memoryMap.put(memoryId, entry);
        log.info("Added memory with ID: {}", memoryId);
    }

    @Override
    public List<VectorSearchResult> searchSimilar(String query, int topK) {
        double[] queryEmbedding = embeddingGenerator.generateEmbedding(query);
        return memoryMap.values().stream()
                .map(entry -> new VectorSearchResult(
                        entry.memoryId,
                        entry.content,
                        calculateCosineSimilarity(queryEmbedding, entry.embedding),
                        entry.metadata
                ))
                .sorted(Comparator.comparingDouble(VectorSearchResult::getSimilarity).reversed())
                .limit(topK)
                .collect(Collectors.toList());
    }

    @Override
    public List<VectorSearchResult> searchBySession(String sessionId, int limit) {
        return memoryMap.values().stream()
                .filter(entry -> entry.metadata != null 
                        && sessionId.equals(entry.metadata.get("sessionId")))
                .map(entry -> new VectorSearchResult(
                        entry.memoryId,
                        entry.content,
                        1.0,
                        entry.metadata
                ))
                .sorted(Comparator.comparingDouble(VectorSearchResult::getSimilarity).reversed())
                .limit(limit)
                .collect(Collectors.toList());
    }

    @Override
    public void deleteMemory(String memoryId) {
        memoryMap.remove(memoryId);
        log.info("Deleted memory with ID: {}", memoryId);
    }

    @Override
    public void clearAll() {
        memoryMap.clear();
        log.info("Cleared all memories");
    }

    private double calculateCosineSimilarity(double[] v1, double[] v2) {
        if (v1.length != v2.length) {
            return 0.0;
        }
        double dotProduct = 0.0;
        double norm1 = 0.0;
        double norm2 = 0.0;
        
        for (int i = 0; i < v1.length; i++) {
            dotProduct += v1[i] * v2[i];
            norm1 += v1[i] * v1[i];
            norm2 += v2[i] * v2[i];
        }
        
        if (norm1 == 0.0 || norm2 == 0.0) {
            return 0.0;
        }
        
        return dotProduct / (Math.sqrt(norm1) * Math.sqrt(norm2));
    }

    private static class MemoryEntry {
        String memoryId;
        String content;
        double[] embedding;
        Map<String, Object> metadata;

        MemoryEntry(String memoryId, String content, double[] embedding, Map<String, Object> metadata) {
            this.memoryId = memoryId;
            this.content = content;
            this.embedding = embedding;
            this.metadata = metadata;
        }
    }

    public static class SimpleEmbeddingGenerator implements EmbeddingGenerator {
        @Override
        public double[] generateEmbedding(String text) {
            int dimension = 32;
            double[] embedding = new double[dimension];
            int hash = text.hashCode();
            Random random = new Random(hash);
            
            for (int i = 0; i < dimension; i++) {
                embedding[i] = random.nextDouble() * 2 - 1;
            }
            return normalize(embedding);
        }

        @Override
        public String getModelName() {
            return "simple-hash";
        }

        @Override
        public int getDimension() {
            return 32;
        }

        private double[] normalize(double[] vec) {
            double norm = 0.0;
            for (double v : vec) {
                norm += v * v;
            }
            norm = Math.sqrt(norm);
            if (norm > 0) {
                for (int i = 0; i < vec.length; i++) {
                    vec[i] /= norm;
                }
            }
            return vec;
        }
    }
}
