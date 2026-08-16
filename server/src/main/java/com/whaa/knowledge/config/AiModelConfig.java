package com.whaa.knowledge.config;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.client.advisor.SimpleLoggerAdvisor;
import org.springframework.ai.deepseek.DeepSeekChatModel;
import org.springframework.ai.deepseek.DeepSeekChatOptions;
import org.springframework.ai.deepseek.api.DeepSeekApi;
import org.springframework.ai.ollama.OllamaChatModel;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class AiModelConfig {

    @Bean("ollamaChatClient")
    ChatClient ollamaChatClient(OllamaChatModel chatModel) {
        return ChatClient.builder(chatModel).defaultAdvisors(new SimpleLoggerAdvisor()).build();
    }

    @Bean("deepSeekChatClient")
    ChatClient deepSeekChatClient(AppProperties properties) {
        AppProperties.DeepSeek config = properties.deepseek();
        DeepSeekApi api = DeepSeekApi.builder()
                .baseUrl(config.baseUrl())
                .apiKey(config.apiKey())
                .build();
        DeepSeekChatOptions options = DeepSeekChatOptions.builder()
                .model(config.model())
                .build();
        DeepSeekChatModel chatModel = DeepSeekChatModel.builder()
                .deepSeekApi(api)
                .options(options)
                .build();
        return ChatClient.builder(chatModel).defaultAdvisors(new SimpleLoggerAdvisor()).build();
    }
}
