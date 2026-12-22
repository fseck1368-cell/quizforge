package com.quizforge.controller.rest;

import com.quizforge.model.Quiz;
import com.quizforge.model.QuizAttempt;
import com.quizforge.repository.QuizAttemptRepository;
import com.quizforge.repository.QuizRepository;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/stats")
@Tag(name = "Statistiques", description = "Endpoints de statistiques : vue globale et detaillee des performances par quiz")
public class StatsRestController {

    private final QuizRepository quizRepository;
    private final QuizAttemptRepository attemptRepository;

    public StatsRestController(QuizRepository quizRepository, QuizAttemptRepository attemptRepository) {
        this.quizRepository = quizRepository;
        this.attemptRepository = attemptRepository;
    }

    @Operation(summary = "Statistiques globales", description = "Retourne les statistiques globales de l'enseignant connecte : nombre de quiz, tentatives et resultats detailles")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Statistiques globales retournees avec succes"),
            @ApiResponse(responseCode = "401", description = "Utilisateur non authentifie")
    })
    @GetMapping
    public ResponseEntity<?> globalStats(Authentication auth) {
        List<Quiz> myQuizzes = quizRepository.findByCreatedByOrderByCreatedAtDesc(auth.getName());
        List<QuizAttempt> allResults = new ArrayList<>();
        for (Quiz quiz : myQuizzes) {
            allResults.addAll(attemptRepository.findByQuizIdOrderByCompletedAtDesc(quiz.getId()));
        }

        return ResponseEntity.ok(Map.of(
                "totalQuizzes", myQuizzes.size(),
                "totalAttempts", allResults.size(),
                "results", allResults,
                "myQuizzes", myQuizzes
        ));
    }

    @Operation(summary = "Statistiques d'un quiz", description = "Retourne les statistiques detaillees d'un quiz specifique : tentatives, score moyen, temps moyen")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Statistiques du quiz retournees avec succes"),
            @ApiResponse(responseCode = "404", description = "Quiz introuvable")
    })
    @GetMapping("/quiz/{id}")
    public ResponseEntity<?> quizStats(
            @Parameter(description = "Identifiant unique du quiz", required = true)
            @PathVariable Long id) {
        Quiz quiz = quizRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Quiz introuvable"));
        List<QuizAttempt> attempts = attemptRepository.findByQuizIdOrderByCompletedAtDesc(id);
        Double avgScore = attemptRepository.getAverageScoreByQuizId(id);
        Long attemptCount = attemptRepository.countAttemptsByQuizId(id);
        Double avgTime = attemptRepository.getAverageTimeByQuizId(id);

        return ResponseEntity.ok(Map.of(
                "quiz", quiz,
                "attempts", attempts,
                "avgScore", avgScore != null ? avgScore : 0.0,
                "attemptCount", attemptCount,
                "avgTime", avgTime != null ? avgTime : 0.0
        ));
    }
}
