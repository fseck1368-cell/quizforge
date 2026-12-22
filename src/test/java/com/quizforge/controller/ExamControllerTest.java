package com.quizforge.controller;

import com.quizforge.llm.LlmClient;
import com.quizforge.model.*;
import com.quizforge.repository.QuizAttemptRepository;
import com.quizforge.repository.QuizRepository;
import com.quizforge.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class ExamControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private QuizRepository quizRepository;

    @Autowired
    private QuizAttemptRepository attemptRepository;

    @Autowired
    private UserRepository userRepository;

    @MockBean
    private LlmClient llmClient;

    private Quiz testQuiz;

    @BeforeEach
    void setUp() {
        attemptRepository.deleteAll();
        quizRepository.deleteAll();
        userRepository.deleteAll();

        testQuiz = new Quiz();
        testQuiz.setTitle("Test Quiz");
        testQuiz.setSubject("Java");
        testQuiz.setDifficulty(Difficulty.EASY);
        testQuiz.setBloomLevel(BloomLevel.REMEMBER);
        testQuiz.setCreatedBy("prof");

        Question q = new Question();
        q.setText("What is Java?");
        q.setBloomLevel(BloomLevel.REMEMBER);
        Answer a1 = new Answer();
        a1.setText("A language");
        a1.setCorrect(true);
        Answer a2 = new Answer();
        a2.setText("A database");
        a2.setCorrect(false);
        q.addAnswer(a1);
        q.addAnswer(a2);
        testQuiz.addQuestion(q);

        testQuiz = quizRepository.save(testQuiz);
    }

    @Test
    void examPage_shouldBeAccessibleWithoutAuth() throws Exception {
        mockMvc.perform(get("/exam/" + testQuiz.getId()))
                .andExpect(status().isOk());
    }

    @Test
    void submitExam_shouldReturnScore() throws Exception {
        Long answerId = testQuiz.getQuestions().get(0).getAnswers().get(0).getId();
        String json = "{\"studentName\":\"testStudent\",\"answers\":[" + answerId + "],\"timeSpentSeconds\":30}";

        mockMvc.perform(post("/exam/" + testQuiz.getId() + "/submit")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.score").value(1))
                .andExpect(jsonPath("$.attemptId").exists());
    }

    @Test
    void submitExam_shouldRejectDuplicateAttempt() throws Exception {
        QuizAttempt existing = new QuizAttempt();
        existing.setQuiz(testQuiz);
        existing.setStudentName("duplicateStudent");
        existing.setScore(1);
        existing.setTotalQuestions(1);
        attemptRepository.save(existing);

        Long answerId = testQuiz.getQuestions().get(0).getAnswers().get(0).getId();
        String json = "{\"studentName\":\"duplicateStudent\",\"answers\":[" + answerId + "],\"timeSpentSeconds\":30}";

        // The RuntimeException thrown results in a non-successful response
        mockMvc.perform(post("/exam/" + testQuiz.getId() + "/submit")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json))
                .andExpect(result -> assertTrue(
                        result.getResponse().getStatus() >= 400 ||
                        result.getResponse().getContentAsString().contains("deja passe")));
    }

    @Test
    void checkAttempts_shouldReturnAllowed_whenNoAttemptExists() throws Exception {
        String json = "{\"studentName\":\"newStudent\"}";

        mockMvc.perform(post("/exam/" + testQuiz.getId() + "/check-attempts")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.allowed").value(true));
    }

    @Test
    void checkAttempts_shouldReturnBlocked_whenAttemptExists() throws Exception {
        QuizAttempt existing = new QuizAttempt();
        existing.setQuiz(testQuiz);
        existing.setStudentName("blockedStudent");
        existing.setScore(1);
        existing.setTotalQuestions(1);
        attemptRepository.save(existing);

        String json = "{\"studentName\":\"blockedStudent\"}";

        mockMvc.perform(post("/exam/" + testQuiz.getId() + "/check-attempts")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.allowed").value(false));
    }

    @Test
    @WithMockUser(username = "student1", roles = "STUDENT")
    void examPage_shouldShowAlreadyPassed_whenStudentAlreadyTookExam() throws Exception {
        User student = new User();
        student.setUsername("student1");
        student.setPassword("$2a$10$dummy");
        student.setRole(Role.STUDENT);
        userRepository.save(student);

        QuizAttempt attempt = new QuizAttempt();
        attempt.setQuiz(testQuiz);
        attempt.setStudentName("student1");
        attempt.setScore(1);
        attempt.setTotalQuestions(1);
        attemptRepository.save(attempt);

        mockMvc.perform(get("/exam/" + testQuiz.getId()))
                .andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Examen deja passe")));
    }
}
