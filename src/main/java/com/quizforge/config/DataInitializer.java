package com.quizforge.config;

import com.quizforge.model.Role;
import com.quizforge.model.User;
import com.quizforge.repository.UserRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.password.PasswordEncoder;

@Configuration
public class DataInitializer {

    @Bean
    CommandLineRunner initUsers(UserRepository userRepository, PasswordEncoder passwordEncoder) {
        return args -> {
            if (!userRepository.existsByUsername("admin")) {
                User admin = new User();
                admin.setUsername("admin");
                admin.setPassword(passwordEncoder.encode("Alm@dies123"));
                admin.setEmail("admin@quizforge.com");
                admin.setRole(Role.ADMIN);
                userRepository.save(admin);
            }
        };
    }
}
