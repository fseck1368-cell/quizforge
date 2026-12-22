package com.quizforge.controller;

import com.quizforge.model.Quiz;
import com.quizforge.model.QuizAttempt;
import com.quizforge.model.Role;
import com.quizforge.model.User;
import com.quizforge.repository.QuizAttemptRepository;
import com.quizforge.repository.QuizRepository;
import com.quizforge.repository.UserRepository;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

import java.security.Principal;
import java.util.ArrayList;
import java.util.List;

@Controller
public class StatsController {

    private final QuizRepository quizRepository;
    private final QuizAttemptRepository attemptRepository;
    private final UserRepository userRepository;

    public StatsController(QuizRepository quizRepository, QuizAttemptRepository attemptRepository,
                           UserRepository userRepository) {
        this.quizRepository = quizRepository;
        this.attemptRepository = attemptRepository;
        this.userRepository = userRepository;
    }

    @GetMapping("/stats")
    public String globalStats(Model model, Principal principal) {
        User currentUser = userRepository.findByUsername(principal.getName()).orElse(null);

        List<Quiz> myQuizzes;
        List<QuizAttempt> allResults;

        if (currentUser != null && currentUser.getRole() == Role.ADMIN) {
            // Admin voit TOUS les quiz et TOUS les resultats
            myQuizzes = quizRepository.findAll();
            allResults = attemptRepository.findTop50ByOrderByCompletedAtDesc();
        } else {
            // Teacher voit seulement ses propres quiz
            myQuizzes = quizRepository.findByCreatedByOrderByCreatedAtDesc(principal.getName());
            allResults = new ArrayList<>();
            for (Quiz quiz : myQuizzes) {
                allResults.addAll(attemptRepository.findByQuizIdOrderByCompletedAtDesc(quiz.getId()));
            }
        }

        model.addAttribute("totalQuizzes", myQuizzes.size());
        model.addAttribute("totalAttempts", allResults.size());
        model.addAttribute("results", allResults);
        model.addAttribute("myQuizzes", myQuizzes);
        model.addAttribute("isAdmin", currentUser != null && currentUser.getRole() == Role.ADMIN);
        return "stats";
    }

    @GetMapping("/stats/quiz/{id}")
    public String quizStats(@PathVariable Long id, Model model) {
        var quiz = quizRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Quiz introuvable"));
        List<QuizAttempt> attempts = attemptRepository.findByQuizIdOrderByCompletedAtDesc(id);
        Double avgScore = attemptRepository.getAverageScoreByQuizId(id);
        Long attemptCount = attemptRepository.countAttemptsByQuizId(id);
        Double avgTime = attemptRepository.getAverageTimeByQuizId(id);

        model.addAttribute("quiz", quiz);
        model.addAttribute("attempts", attempts);
        model.addAttribute("avgScore", avgScore != null ? avgScore : 0.0);
        model.addAttribute("attemptCount", attemptCount);
        model.addAttribute("avgTime", avgTime != null ? avgTime : 0.0);
        return "quiz-stats";
    }
}
