package com.quizforge.controller;

import com.quizforge.model.Quiz;
import com.quizforge.model.QuizAttempt;
import com.quizforge.repository.QuizRepository;
import com.quizforge.service.LeaderboardService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

import java.util.List;

@Controller
public class LeaderboardController {

    private final LeaderboardService leaderboardService;
    private final QuizRepository quizRepository;

    public LeaderboardController(LeaderboardService leaderboardService, QuizRepository quizRepository) {
        this.leaderboardService = leaderboardService;
        this.quizRepository = quizRepository;
    }

    @GetMapping("/leaderboard")
    public String globalLeaderboard(Model model) {
        List<QuizAttempt> leaderboard = leaderboardService.getGlobalLeaderboard();
        model.addAttribute("leaderboard", leaderboard);
        model.addAttribute("title", "Classement Global");
        return "leaderboard";
    }

    @GetMapping("/leaderboard/quiz/{id}")
    public String quizLeaderboard(@PathVariable Long id, Model model) {
        Quiz quiz = quizRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Quiz introuvable"));
        List<QuizAttempt> leaderboard = leaderboardService.getLeaderboard(id);
        model.addAttribute("leaderboard", leaderboard);
        model.addAttribute("quiz", quiz);
        model.addAttribute("title", "Classement: " + quiz.getTitle());
        return "leaderboard";
    }
}
