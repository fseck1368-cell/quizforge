package com.quizforge.controller.rest;

import com.quizforge.model.Question;
import com.quizforge.service.RevisionService;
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
@RequestMapping("/api/revision")
@Tag(name = "Revision", description = "Endpoints de revision : mode revision base sur les questions echouees pour ameliorer les performances")
public class RevisionRestController {

    private final RevisionService revisionService;

    public RevisionRestController(RevisionService revisionService) {
        this.revisionService = revisionService;
    }

    @Operation(summary = "Questions de revision par quiz", description = "Retourne les questions les plus echouees d'un quiz specifique pour permettre la revision ciblee")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Questions de revision retournees avec succes"),
            @ApiResponse(responseCode = "404", description = "Quiz introuvable")
    })
    @GetMapping("/quiz/{id}")
    public ResponseEntity<?> revisionByQuiz(
            @Parameter(description = "Identifiant unique du quiz", required = true)
            @PathVariable Long id) {
        List<Question> failedQuestions = revisionService.getFailedQuestions(id);
        return ResponseEntity.ok(Map.of("questions", failedQuestions, "mode", "quiz", "quizId", id));
    }

    @Operation(summary = "Questions de revision par etudiant", description = "Retourne les questions echouees par un etudiant specifique pour une revision personnalisee")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Questions de revision retournees avec succes")
    })
    @GetMapping("/student/{name}")
    public ResponseEntity<?> revisionByStudent(
            @Parameter(description = "Nom de l'etudiant", required = true)
            @PathVariable String name) {
        List<Question> failedQuestions = revisionService.getFailedQuestionsForStudent(name);
        return ResponseEntity.ok(Map.of("questions", failedQuestions, "mode", "student", "studentName", name));
    }
}
