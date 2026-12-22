package com.quizforge.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.quizforge.llm.LlmClient;
import com.quizforge.model.*;
import com.quizforge.repository.QuizRepository;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class QuestionRegenerationService {

    private final LlmClient llmClient;
    private final QuizRepository quizRepository;
    private final ObjectMapper objectMapper;

    public QuestionRegenerationService(@Qualifier("claudeClient") LlmClient llmClient,
                                        QuizRepository quizRepository, ObjectMapper objectMapper) {
        this.llmClient = llmClient;
        this.quizRepository = quizRepository;
        this.objectMapper = objectMapper;
    }

    @Transactional
    public Question regenerateQuestion(Long quizId, int questionIndex) {
        Quiz quiz = quizRepository.findById(quizId)
                .orElseThrow(() -> new RuntimeException("Quiz introuvable"));

        if (questionIndex < 0 || questionIndex >= quiz.getQuestions().size()) {
            throw new RuntimeException("Index de question invalide");
        }

        Question oldQuestion = quiz.getQuestions().get(questionIndex);

        String prompt = String.format(
            "Genere UNE SEULE nouvelle question de QCM differente sur le sujet: %s\n" +
            "Difficulte: %s\n" +
            "Niveau Bloom: %s\n" +
            "Nombre de reponses: %d\n" +
            "La question precedente etait: \"%s\" - genere une question DIFFERENTE.\n\n" +
            "Reponds en JSON:\n" +
            "{\"text\": \"...\", \"bloomLevel\": \"%s\", \"answers\": [{\"text\": \"...\", \"correct\": true/false}]}",
            quiz.getSubject(), quiz.getDifficulty(), oldQuestion.getBloomLevel(),
            oldQuestion.getAnswers().size(), oldQuestion.getText(), oldQuestion.getBloomLevel()
        );

        String response = llmClient.generate(prompt);
        String json = extractJson(response);

        try {
            JsonNode node = objectMapper.readTree(json);
            Question newQuestion = new Question();
            newQuestion.setText(node.get("text").asText());
            newQuestion.setBloomLevel(BloomLevel.valueOf(node.get("bloomLevel").asText()));
            newQuestion.setPoints(oldQuestion.getPoints());

            for (JsonNode aNode : node.get("answers")) {
                Answer answer = new Answer();
                answer.setText(aNode.get("text").asText());
                answer.setCorrect(aNode.get("correct").asBoolean());
                newQuestion.addAnswer(answer);
            }

            oldQuestion.getAnswers().clear();
            oldQuestion.setText(newQuestion.getText());
            oldQuestion.setBloomLevel(newQuestion.getBloomLevel());
            for (Answer a : newQuestion.getAnswers()) {
                Answer copy = new Answer();
                copy.setText(a.getText());
                copy.setCorrect(a.isCorrect());
                oldQuestion.addAnswer(copy);
            }

            quizRepository.save(quiz);
            return oldQuestion;
        } catch (Exception e) {
            throw new RuntimeException("Erreur lors de la regeneration: " + e.getMessage(), e);
        }
    }

    private String extractJson(String response) {
        String trimmed = response.trim();
        if (trimmed.startsWith("```json")) trimmed = trimmed.substring(7);
        if (trimmed.startsWith("```")) trimmed = trimmed.substring(3);
        if (trimmed.endsWith("```")) trimmed = trimmed.substring(0, trimmed.length() - 3);
        return trimmed.trim();
    }
}
