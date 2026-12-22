package com.quizforge.config;

import com.quizforge.llm.ClaudeClient;
import com.quizforge.llm.LlmClient;
import com.quizforge.llm.OpenAiClient;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;

@Configuration
public class LlmConfig {

    @Bean
    @Primary
    public LlmClient llmClient(
            @Value("${llm.provider}") String provider,
            ClaudeClient claudeClient,
            OpenAiClient openAiClient) {

        return switch (provider.toLowerCase()) {
            case "openai" -> openAiClient;
            default -> claudeClient;
        };
    }
}
