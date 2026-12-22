package com.quizforge.llm;

public interface LlmClient {

    String generate(String prompt);

    String getProviderName();
}
