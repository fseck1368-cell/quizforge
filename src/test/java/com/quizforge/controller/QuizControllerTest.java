package com.quizforge.controller;

import com.quizforge.llm.LlmClient;
import com.quizforge.model.*;
import com.quizforge.repository.QuizRepository;
import com.quizforge.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class QuizControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private QuizRepository quizRepository;

    @Autowired
    private UserRepository userRepository;

    @MockBean
    private LlmClient llmClient;

    @BeforeEach
    void setUp() {
        quizRepository.deleteAll();
        userRepository.deleteAll();
    }

    @Test
    @WithMockUser(username = "teacher1", roles = "TEACHER")
    void homePage_asTeacher_shouldShowGenerateForm() throws Exception {
        User teacher = new User();
        teacher.setUsername("teacher1");
        teacher.setPassword("$2a$10$dummy");
        teacher.setRole(Role.TEACHER);
        userRepository.save(teacher);

        mockMvc.perform(get("/"))
                .andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Generer un QCM")));
    }

    @Test
    @WithMockUser(username = "admin1", roles = "ADMIN")
    void homePage_asAdmin_shouldShowAllQuizzes() throws Exception {
        User admin = new User();
        admin.setUsername("admin1");
        admin.setPassword("$2a$10$dummy");
        admin.setRole(Role.ADMIN);
        userRepository.save(admin);

        Quiz quiz = new Quiz();
        quiz.setTitle("Other Teacher Quiz");
        quiz.setSubject("Maths");
        quiz.setDifficulty(Difficulty.EASY);
        quiz.setBloomLevel(BloomLevel.REMEMBER);
        quiz.setCreatedBy("otherTeacher");
        quizRepository.save(quiz);

        mockMvc.perform(get("/"))
                .andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Other Teacher Quiz")));
    }

    @Test
    @WithMockUser(username = "student1", roles = "STUDENT")
    void homePage_asStudent_shouldShowAssignedQuizzes() throws Exception {
        User student = new User();
        student.setUsername("student1");
        student.setPassword("$2a$10$dummy");
        student.setRole(Role.STUDENT);
        userRepository.save(student);

        mockMvc.perform(get("/"))
                .andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Mes examens assignes")));
    }

    @Test
    @WithMockUser(username = "teacher1", roles = "TEACHER")
    void generate_asTeacher_shouldCreateQuiz() throws Exception {
        User teacher = new User();
        teacher.setUsername("teacher1");
        teacher.setPassword("$2a$10$dummy");
        teacher.setRole(Role.TEACHER);
        userRepository.save(teacher);

        String mockResponse = """
                {"title":"QCM Test","questions":[{"text":"Q1?","bloomLevel":"UNDERSTAND","answers":[{"text":"A","correct":true},{"text":"B","correct":false}]}]}
                """;
        when(llmClient.generate(anyString())).thenReturn(mockResponse);

        mockMvc.perform(post("/generate")
                        .with(csrf())
                        .param("subject", "Test")
                        .param("difficulty", "EASY")
                        .param("bloomLevel", "UNDERSTAND")
                        .param("numberOfQuestions", "1")
                        .param("numberOfAnswers", "2"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrlPattern("/quiz/*"));
    }

    @Test
    void homePage_withoutAuth_shouldRedirectToLogin() throws Exception {
        mockMvc.perform(get("/"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrlPattern("**/login"));
    }
}
