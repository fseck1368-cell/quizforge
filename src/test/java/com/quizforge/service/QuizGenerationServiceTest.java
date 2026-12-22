package com.quizforge.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.quizforge.dto.GenerateRequest;
import com.quizforge.llm.LlmClient;
import com.quizforge.model.BloomLevel;
import com.quizforge.model.Difficulty;
import com.quizforge.model.Quiz;
import com.quizforge.repository.QuizRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class QuizGenerationServiceTest {

    @Mock
    private LlmClient llmClient;

    @Mock
    private QuizRepository quizRepository;

    private QuizGenerationService quizGenerationService;

    @BeforeEach
    void setUp() {
        PromptBuilder promptBuilder = new PromptBuilder();
        ObjectMapper objectMapper = new ObjectMapper();
        quizGenerationService = new QuizGenerationService(llmClient, promptBuilder, quizRepository, objectMapper);
    }

    @Test
    void generateQuiz_shouldThrowException_whenSubjectIsBlank() {
        GenerateRequest request = new GenerateRequest();
        request.setSubject("");
        request.setNumberOfQuestions(5);
        request.setNumberOfAnswers(4);

        assertThrows(IllegalArgumentException.class, () -> quizGenerationService.generateQuiz(request));
    }

    @Test
    void generateQuiz_shouldThrowException_whenSubjectIsNull() {
        GenerateRequest request = new GenerateRequest();
        request.setSubject(null);
        request.setNumberOfQuestions(5);
        request.setNumberOfAnswers(4);

        assertThrows(IllegalArgumentException.class, () -> quizGenerationService.generateQuiz(request));
    }

    @Test
    void generateQuiz_shouldThrowException_whenTooManyQuestions() {
        GenerateRequest request = new GenerateRequest();
        request.setSubject("Java");
        request.setNumberOfQuestions(31);
        request.setNumberOfAnswers(4);

        assertThrows(IllegalArgumentException.class, () -> quizGenerationService.generateQuiz(request));
    }

    @Test
    void generateQuiz_shouldThrowException_whenTooFewQuestions() {
        GenerateRequest request = new GenerateRequest();
        request.setSubject("Java");
        request.setNumberOfQuestions(0);
        request.setNumberOfAnswers(4);

        assertThrows(IllegalArgumentException.class, () -> quizGenerationService.generateQuiz(request));
    }

    @Test
    void generateQuiz_shouldThrowException_whenTooManyAnswers() {
        GenerateRequest request = new GenerateRequest();
        request.setSubject("Java");
        request.setNumberOfQuestions(5);
        request.setNumberOfAnswers(7);

        assertThrows(IllegalArgumentException.class, () -> quizGenerationService.generateQuiz(request));
    }

    @Test
    void generateQuiz_shouldThrowException_whenTooFewAnswers() {
        GenerateRequest request = new GenerateRequest();
        request.setSubject("Java");
        request.setNumberOfQuestions(5);
        request.setNumberOfAnswers(1);

        assertThrows(IllegalArgumentException.class, () -> quizGenerationService.generateQuiz(request));
    }

    @Test
    void generateQuiz_shouldReturnQuiz_whenValidRequest() {
        GenerateRequest request = new GenerateRequest();
        request.setSubject("Java");
        request.setDifficulty(Difficulty.MEDIUM);
        request.setBloomLevel(BloomLevel.UNDERSTAND);
        request.setNumberOfQuestions(2);
        request.setNumberOfAnswers(4);

        String mockLlmResponse = """
                {
                  "title": "QCM Java",
                  "questions": [
                    {
                      "text": "Qu'est-ce que Java?",
                      "bloomLevel": "UNDERSTAND",
                      "answers": [
                        {"text": "Un langage de programmation", "correct": true},
                        {"text": "Un systeme d'exploitation", "correct": false},
                        {"text": "Un navigateur web", "correct": false},
                        {"text": "Une base de donnees", "correct": false}
                      ]
                    },
                    {
                      "text": "Quel est le type de retour de main?",
                      "bloomLevel": "UNDERSTAND",
                      "answers": [
                        {"text": "void", "correct": true},
                        {"text": "int", "correct": false},
                        {"text": "String", "correct": false},
                        {"text": "boolean", "correct": false}
                      ]
                    }
                  ]
                }
                """;

        when(llmClient.generate(anyString())).thenReturn(mockLlmResponse);
        when(quizRepository.save(any(Quiz.class))).thenAnswer(invocation -> invocation.getArgument(0));

        Quiz quiz = quizGenerationService.generateQuiz(request);

        assertNotNull(quiz);
        assertEquals("QCM Java", quiz.getTitle());
        assertEquals(2, quiz.getQuestions().size());
        assertEquals(4, quiz.getQuestions().get(0).getAnswers().size());
    }
}
