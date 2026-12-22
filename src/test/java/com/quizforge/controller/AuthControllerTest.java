package com.quizforge.controller;

import com.quizforge.model.User;
import com.quizforge.repository.InviteCodeRepository;
import com.quizforge.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class AuthControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UserRepository userRepository;

    @Test
    void loginPage_shouldReturnLoginView() throws Exception {
        mockMvc.perform(get("/login"))
                .andExpect(status().isOk())
                .andExpect(view().name("login"));
    }

    @Test
    void registerPage_shouldReturnRegisterView() throws Exception {
        mockMvc.perform(get("/register"))
                .andExpect(status().isOk())
                .andExpect(view().name("register"));
    }

    @Test
    void register_shouldRejectWeakPassword_tooShort() throws Exception {
        mockMvc.perform(post("/register").with(csrf())
                        .param("username", "testuser1")
                        .param("password", "Ab1!")
                        .param("email", "test@test.com")
                        .param("role", "STUDENT"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/register"))
                .andExpect(flash().attributeExists("error"));
    }

    @Test
    void register_shouldRejectWeakPassword_noUppercase() throws Exception {
        mockMvc.perform(post("/register").with(csrf())
                        .param("username", "testuser2")
                        .param("password", "abcdefgh1!")
                        .param("email", "test2@test.com")
                        .param("role", "STUDENT"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/register"))
                .andExpect(flash().attributeExists("error"));
    }

    @Test
    void register_shouldRejectWeakPassword_noSpecialChar() throws Exception {
        mockMvc.perform(post("/register").with(csrf())
                        .param("username", "testuser3")
                        .param("password", "Abcdefgh1")
                        .param("email", "test3@test.com")
                        .param("role", "STUDENT"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/register"))
                .andExpect(flash().attributeExists("error"));
    }

    @Test
    void register_shouldAcceptValidPassword() throws Exception {
        mockMvc.perform(post("/register").with(csrf())
                        .param("username", "validuser")
                        .param("password", "ValidPass1!")
                        .param("email", "valid@test.com")
                        .param("role", "STUDENT"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login"))
                .andExpect(flash().attributeExists("success"));
    }

    @Test
    void register_shouldRejectDuplicateUsername() throws Exception {
        // First register a user
        User user = new User();
        user.setUsername("existinguser");
        user.setPassword("$2a$10$dummyhashedpassword");
        user.setEmail("existing@test.com");
        userRepository.save(user);

        // Try to register with same username
        mockMvc.perform(post("/register").with(csrf())
                        .param("username", "existinguser")
                        .param("password", "ValidPass1!")
                        .param("email", "another@test.com")
                        .param("role", "STUDENT"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/register"))
                .andExpect(flash().attributeExists("error"));
    }

    @Test
    void register_shouldRejectTeacherWithoutInviteCode() throws Exception {
        mockMvc.perform(post("/register").with(csrf())
                        .param("username", "teacheruser")
                        .param("password", "ValidPass1!")
                        .param("email", "teacher@test.com")
                        .param("role", "TEACHER"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/register"))
                .andExpect(flash().attributeExists("error"));
    }
}
