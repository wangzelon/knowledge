package com.whaa.knowledge.chat.pojo;

public enum AiPlatform {
    OLLAMA,
    DEEPSEEK;

    public static AiPlatform defaultIfNull(AiPlatform platform) {
        return platform == null ? OLLAMA : platform;
    }
}
