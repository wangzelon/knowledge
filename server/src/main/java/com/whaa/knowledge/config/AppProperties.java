package com.whaa.knowledge.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "app")
public record AppProperties(Jwt jwt, Minio minio, InitialAdmin initialAdmin, DeepSeek deepseek, Rag rag) {
    public record Jwt(String secret, long expirationSeconds) {
    }

    public record Minio(String endpoint, String accessKey, String secretKey, String bucket) {
    }

    public record InitialAdmin(String username, String password) {
    }

    public record DeepSeek(String baseUrl, String apiKey, String model) {
    }

    public record Rag(double similarityThreshold, int topK) {
    }
}
