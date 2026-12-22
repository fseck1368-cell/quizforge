package com.quizforge.service;

import com.quizforge.llm.LlmClient;
import com.quizforge.model.Answer;
import com.quizforge.model.Question;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;

@Service
public class FeedbackService {

    private final LlmClient llmClient;

    public FeedbackService(@Qualifier("claudeClient") LlmClient llmClient) {
        this.llmClient = llmClient;
    }

    public String generateFeedback(Question question, Answer selectedAnswer) {
        String prompt = String.format(
            "L'etudiant a repondu a cette question de QCM:\n\n" +
            "Question: %s\n\n" +
            "Sa reponse (INCORRECTE): %s\n\n" +
            "La bonne reponse est: %s\n\n" +
            "Explique brievement (3-4 phrases max) pourquoi sa reponse est incorrecte et pourquoi la bonne reponse est correcte. " +
            "Sois pedagogique et encourageant. Reponds en francais.",
            question.getText(),
            selectedAnswer.getText(),
            question.getAnswers().stream().filter(Answer::isCorrect).findFirst().map(Answer::getText).orElse("N/A")
        );
        return llmClient.generate(prompt);
    }
}
