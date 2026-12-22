package com.quizforge.controller.rest;

import com.quizforge.model.Quiz;
import com.quizforge.model.QuizAttempt;
import com.quizforge.repository.QuizRepository;
import com.quizforge.service.LeaderboardService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/leaderboard")
@Tag(name = "Classement", description = "Endpoints de classement : classement global et par quiz des meilleurs scores")
public class LeaderboardRestController {

    private final LeaderboardService leaderboardService;
    private final QuizRepository quizRepository;

    public LeaderboardRestController(LeaderboardService leaderboardService, QuizRepository quizRepository) {
        this.leaderboardService = leaderboardService;
        this.quizRepository = quizRepository;
    }

    @Operation(summary = "Classement global", description = "Retourne le classement global de tous les etudiants toutes tentatives confondues")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Classement global retourne avec succes")
    })
    @GetMapping
    public ResponseEntity<?> globalLeaderboard() {
        List<QuizAttempt> leaderboard = leaderboardService.getGlobalLeaderboard();
        return ResponseEntity.ok(Map.of("leaderboard", leaderboard, "title", "Classement Global"));
    }

    @Operation(summary = "Classement par quiz", description = "Retourne le classement des etudiants pour un quiz specifique")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Classement du quiz retourne avec succes"),
            @ApiResponse(responseCode = "404", description = "Quiz introuvable")
    })
    @GetMapping("/quiz/{id}")
    public ResponseEntity<?> quizLeaderboard(
            @Parameter(description = "Identifiant unique du quiz", required = true)
            @PathVariable Long id) {
        Quiz quiz = quizRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Quiz introuvable"));
        List<QuizAttempt> leaderboard = leaderboardService.getLeaderboard(id);
        return ResponseEntity.ok(Map.of("leaderboard", leaderboard, "quiz", quiz));
    }
}
