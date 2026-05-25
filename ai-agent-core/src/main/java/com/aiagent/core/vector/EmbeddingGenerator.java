package com.aiagent.core.vector;

public interface EmbeddingGenerator {

    double[] generateEmbedding(String text);

    String getModelName();

    int getDimension();
}
