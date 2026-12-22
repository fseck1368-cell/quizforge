package com.quizforge.controller.rest;

import com.quizforge.export.ExcelExporter;
import com.quizforge.export.MoodleExporter;
import com.quizforge.export.PdfExporter;
import com.quizforge.model.Quiz;
import com.quizforge.model.QuizAttempt;
import com.quizforge.repository.QuizAttemptRepository;
import com.quizforge.repository.QuizRepository;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.io.IOException;
import java.util.List;

@RestController
@RequestMapping("/api/export")
@Tag(name = "Export", description = "Endpoints d'export : generation de fichiers PDF, format Moodle (GIFT) et Excel pour les quiz et resultats")
public class ExportRestController {

    private final QuizRepository quizRepository;
    private final PdfExporter pdfExporter;
    private final MoodleExporter moodleExporter;
    private final ExcelExporter excelExporter;
    private final QuizAttemptRepository attemptRepository;

    public ExportRestController(QuizRepository quizRepository, PdfExporter pdfExporter,
                                MoodleExporter moodleExporter, ExcelExporter excelExporter,
                                QuizAttemptRepository attemptRepository) {
        this.quizRepository = quizRepository;
        this.pdfExporter = pdfExporter;
        this.moodleExporter = moodleExporter;
        this.excelExporter = excelExporter;
        this.attemptRepository = attemptRepository;
    }

    @Operation(summary = "Exporter un quiz en PDF", description = "Genere et telecharge le quiz au format PDF avec les questions et reponses")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Fichier PDF genere avec succes"),
            @ApiResponse(responseCode = "404", description = "Quiz introuvable")
    })
    @GetMapping("/quiz/{id}/pdf")
    public ResponseEntity<byte[]> exportPdf(
            @Parameter(description = "Identifiant unique du quiz a exporter", required = true)
            @PathVariable Long id) {
        Quiz quiz = quizRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Quiz introuvable"));
        byte[] pdf = pdfExporter.export(quiz);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=quiz_" + id + ".pdf")
                .contentType(MediaType.APPLICATION_PDF)
                .body(pdf);
    }

    @Operation(summary = "Exporter un quiz au format Moodle (GIFT)", description = "Genere et telecharge le quiz au format GIFT compatible avec la plateforme Moodle")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Fichier GIFT genere avec succes"),
            @ApiResponse(responseCode = "404", description = "Quiz introuvable")
    })
    @GetMapping("/quiz/{id}/moodle")
    public ResponseEntity<String> exportMoodle(
            @Parameter(description = "Identifiant unique du quiz a exporter", required = true)
            @PathVariable Long id) {
        Quiz quiz = quizRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Quiz introuvable"));
        String gift = moodleExporter.exportToGift(quiz);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=quiz_" + id + ".gift")
                .contentType(MediaType.TEXT_PLAIN)
                .body(gift);
    }

    @Operation(summary = "Exporter les resultats en Excel", description = "Genere et telecharge les resultats des tentatives d'un quiz au format Excel (.xlsx)")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Fichier Excel genere avec succes"),
            @ApiResponse(responseCode = "404", description = "Quiz introuvable"),
            @ApiResponse(responseCode = "500", description = "Erreur lors de la generation du fichier Excel")
    })
    @GetMapping("/quiz/{id}/excel")
    public ResponseEntity<byte[]> exportExcel(
            @Parameter(description = "Identifiant unique du quiz dont on exporte les resultats", required = true)
            @PathVariable Long id) throws IOException {
        Quiz quiz = quizRepository.findById(id).orElseThrow(() -> new RuntimeException("Quiz introuvable"));
        List<QuizAttempt> attempts = attemptRepository.findByQuizIdOrderByCompletedAtDesc(id);
        byte[] excel = excelExporter.exportResults(attempts, quiz.getTitle());
        return ResponseEntity.ok()
                .header("Content-Disposition", "attachment; filename=resultats_" + quiz.getId() + ".xlsx")
                .contentType(MediaType.APPLICATION_OCTET_STREAM)
                .body(excel);
    }
}
