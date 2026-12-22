package com.quizforge.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.quizforge.dto.GenerateRequest;
import com.quizforge.llm.LlmClient;
import com.quizforge.model.*;
import com.quizforge.repository.QuizRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class QuizGenerationService {

    private static final Logger log = LoggerFactory.getLogger(QuizGenerationService.class);

    private final LlmClient llmClient;
    private final PromptBuilder promptBuilder;
    private final QuizRepository quizRepository;
    private final ObjectMapper objectMapper;

    public QuizGenerationService(LlmClient llmClient, PromptBuilder promptBuilder,
                                  QuizRepository quizRepository, ObjectMapper objectMapper) {
        this.llmClient = llmClient;
        this.promptBuilder = promptBuilder;
        this.quizRepository = quizRepository;
        this.objectMapper = objectMapper;
    }

    @Transactional
    public Quiz generateQuiz(GenerateRequest request) {
        if (request.getSubject() == null || request.getSubject().isBlank()) {
            throw new IllegalArgumentException("Le sujet est obligatoire");
        }
        if (request.getNumberOfQuestions() < 1 || request.getNumberOfQuestions() > 30) {
            throw new IllegalArgumentException("Le nombre de questions doit etre entre 1 et 30");
        }
        if (request.getNumberOfAnswers() < 2 || request.getNumberOfAnswers() > 6) {
            throw new IllegalArgumentException("Le nombre de reponses doit etre entre 2 et 6");
        }

        log.info("Generation QCM - Sujet: {}, Difficulte: {}, Questions: {}",
                request.getSubject(), request.getDifficulty(), request.getNumberOfQuestions());

        String prompt = promptBuilder.buildQcmPrompt(request);
        String llmResponse = llmClient.generate(prompt);
        Quiz quiz = parseResponse(llmResponse, request);

        return quizRepository.save(quiz);
    }

    private Quiz parseResponse(String response, GenerateRequest request) {
        try {
            String json = extractJson(response);
            JsonNode root = objectMapper.readTree(json);

            Quiz quiz = new Quiz();
            quiz.setTitle(root.get("title").asText());
            quiz.setSubject(request.getSubject());
            quiz.setDifficulty(request.getDifficulty());
            quiz.setBloomLevel(request.getBloomLevel());

            JsonNode questionsNode = root.get("questions");
            for (JsonNode qNode : questionsNode) {
                Question question = new Question();
                question.setText(qNode.get("text").asText());
                question.setBloomLevel(BloomLevel.valueOf(qNode.get("bloomLevel").asText()));

                for (JsonNode aNode : qNode.get("answers")) {
                    Answer answer = new Answer();
                    answer.setText(aNode.get("text").asText());
                    answer.setCorrect(aNode.get("correct").asBoolean());
                    question.addAnswer(answer);
                }

                quiz.addQuestion(question);
            }

            return quiz;
        } catch (Exception e) {
            log.error("Erreur parsing reponse LLM: {}", e.getMessage());
            throw new RuntimeException("Impossible de parser la reponse du LLM", e);
        }
    }

    private String extractJson(String response) {
        String trimmed = response.trim();
        if (trimmed.startsWith("```json")) {
            trimmed = trimmed.substring(7);
        }
        if (trimmed.startsWith("```")) {
            trimmed = trimmed.substring(3);
        }
        if (trimmed.endsWith("```")) {
            trimmed = trimmed.substring(0, trimmed.length() - 3);
        }
        return trimmed.trim();
    }
}
