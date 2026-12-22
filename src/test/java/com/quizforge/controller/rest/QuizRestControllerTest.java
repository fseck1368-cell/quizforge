package com.quizforge.controller.rest;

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
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class QuizRestControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private QuizRepository quizRepository;

    @Autowired
    private UserRepository userRepository;

    @MockBean
    private LlmClient llmClient;

    private Quiz testQuiz;

    @BeforeEach
    void setUp() {
        quizRepository.deleteAll();
        userRepository.deleteAll();

        User teacher = new User();
        teacher.setUsername("prof");
        teacher.setPassword("$2a$10$dummy");
        teacher.setRole(Role.TEACHER);
        userRepository.save(teacher);

        User student = new User();
        student.setUsername("student");
        student.setPassword("$2a$10$dummy");
        student.setRole(Role.STUDENT);
        userRepository.save(student);

        testQuiz = new Quiz();
        testQuiz.setTitle("API Test Quiz");
        testQuiz.setSubject("Spring");
        testQuiz.setDifficulty(Difficulty.MEDIUM);
        testQuiz.setBloomLevel(BloomLevel.APPLY);
        testQuiz.setCreatedBy("prof");
        testQuiz = quizRepository.save(testQuiz);
    }

    @Test
    @WithMockUser(username = "prof", roles = "TEACHER")
    void getMyQuizzes_asTeacher_shouldReturnOwnQuizzes() throws Exception {
        mockMvc.perform(get("/api/quizzes"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].title").value("API Test Quiz"));
    }

    @Test
    @WithMockUser(username = "prof", roles = "TEACHER")
    void getQuizById_shouldReturnQuiz() throws Exception {
        mockMvc.perform(get("/api/quizzes/" + testQuiz.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("API Test Quiz"));
    }

    @Test
    @WithMockUser(username = "prof", roles = "TEACHER")
    void generate_asTeacher_shouldSucceed() throws Exception {
        String mockResponse = """
                {"title":"Generated","questions":[{"text":"Q?","bloomLevel":"APPLY","answers":[{"text":"A","correct":true},{"text":"B","correct":false}]}]}
                """;
        when(llmClient.generate(anyString())).thenReturn(mockResponse);

        mockMvc.perform(post("/api/quizzes/generate")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"subject\":\"Test\",\"numberOfQuestions\":1,\"numberOfAnswers\":2,\"difficulty\":\"EASY\",\"bloomLevel\":\"APPLY\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("Generated"));
    }

    @Test
    @WithMockUser(username = "student", roles = "STUDENT")
    void generate_asStudent_shouldReturn403() throws Exception {
        mockMvc.perform(post("/api/quizzes/generate")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"subject\":\"Test\",\"numberOfQuestions\":1,\"numberOfAnswers\":2,\"difficulty\":\"EASY\",\"bloomLevel\":\"APPLY\"}"))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(username = "prof", roles = "TEACHER")
    void deleteQuiz_asTeacher_shouldSucceed() throws Exception {
        mockMvc.perform(delete("/api/quizzes/" + testQuiz.getId()))
                .andExpect(status().isNoContent());
    }

    @Test
    @WithMockUser(username = "student", roles = "STUDENT")
    void deleteQuiz_asStudent_shouldReturn403() throws Exception {
        mockMvc.perform(delete("/api/quizzes/" + testQuiz.getId()))
                .andExpect(status().isForbidden());
    }

    @Test
    void getQuizzes_withoutAuth_shouldReturn401() throws Exception {
        mockMvc.perform(get("/api/quizzes"))
                .andExpect(status().isUnauthorized());
    }
}
