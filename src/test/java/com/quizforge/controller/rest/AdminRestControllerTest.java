package com.quizforge.controller.rest;

import com.quizforge.llm.LlmClient;
import com.quizforge.model.Role;
import com.quizforge.model.User;
import com.quizforge.repository.InviteCodeRepository;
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

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class AdminRestControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private InviteCodeRepository inviteCodeRepository;

    @MockBean
    private LlmClient llmClient;

    @BeforeEach
    void setUp() {
        inviteCodeRepository.deleteAll();
        userRepository.deleteAll();

        User admin = new User();
        admin.setUsername("admin");
        admin.setPassword("$2a$10$dummy");
        admin.setRole(Role.ADMIN);
        userRepository.save(admin);

        User student = new User();
        student.setUsername("student");
        student.setPassword("$2a$10$dummy");
        student.setRole(Role.STUDENT);
        userRepository.save(student);
    }

    @Test
    @WithMockUser(username = "admin", roles = "ADMIN")
    void getInviteCodes_asAdmin_shouldSucceed() throws Exception {
        mockMvc.perform(get("/api/admin/invite-codes"))
                .andExpect(status().isOk());
    }

    @Test
    @WithMockUser(username = "student", roles = "STUDENT")
    void getInviteCodes_asStudent_shouldReturn403() throws Exception {
        mockMvc.perform(get("/api/admin/invite-codes"))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(username = "admin", roles = "ADMIN")
    void generateCodes_asAdmin_shouldCreateCodes() throws Exception {
        mockMvc.perform(post("/api/admin/invite-codes/generate")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"count\":3,\"expirationDays\":30,\"targetRole\":\"TEACHER\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.count").value(3))
                .andExpect(jsonPath("$.generated").isArray());
    }

    @Test
    void adminRoute_withoutAuth_shouldReturn401() throws Exception {
        mockMvc.perform(get("/api/admin/invite-codes"))
                .andExpect(status().isUnauthorized());
    }
}
