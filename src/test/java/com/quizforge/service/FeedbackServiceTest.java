package com.quizforge.service;

import com.quizforge.llm.LlmClient;
import com.quizforge.model.Answer;
import com.quizforge.model.BloomLevel;
import com.quizforge.model.Question;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class FeedbackServiceTest {

    @Mock
    private LlmClient llmClient;

    private FeedbackService feedbackService;

    @BeforeEach
    void setUp() {
        feedbackService = new FeedbackService(llmClient);
    }

    @Test
    void generateFeedback_shouldReturnLlmResponse() {
        Question question = new Question();
        question.setText("What is Java?");
        question.setBloomLevel(BloomLevel.REMEMBER);

        Answer correctAnswer = new Answer();
        correctAnswer.setText("A programming language");
        correctAnswer.setCorrect(true);
        question.addAnswer(correctAnswer);

        Answer wrongAnswer = new Answer();
        wrongAnswer.setText("A database");
        wrongAnswer.setCorrect(false);
        question.addAnswer(wrongAnswer);

        when(llmClient.generate(anyString())).thenReturn("Java is a programming language, not a database.");

        String feedback = feedbackService.generateFeedback(question, wrongAnswer);

        assertNotNull(feedback);
        assertEquals("Java is a programming language, not a database.", feedback);
    }

    @Test
    void generateFeedback_shouldHandleLlmError() {
        Question question = new Question();
        question.setText("Test?");
        question.setBloomLevel(BloomLevel.UNDERSTAND);

        Answer answer = new Answer();
        answer.setText("Wrong");
        answer.setCorrect(false);
        question.addAnswer(answer);

        when(llmClient.generate(anyString())).thenThrow(new RuntimeException("API error"));

        assertThrows(RuntimeException.class, () -> feedbackService.generateFeedback(question, answer));
    }
}
