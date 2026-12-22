package com.quizforge.controller;

import com.quizforge.export.ExcelExporter;
import com.quizforge.export.MoodleExporter;
import com.quizforge.export.PdfExporter;
import com.quizforge.model.Quiz;
import com.quizforge.model.QuizAttempt;
import com.quizforge.repository.QuizAttemptRepository;
import com.quizforge.repository.QuizRepository;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

import java.io.IOException;
import java.util.List;

@Controller
public class ExportController {

    private final QuizRepository quizRepository;
    private final PdfExporter pdfExporter;
    private final MoodleExporter moodleExporter;
    private final ExcelExporter excelExporter;
    private final QuizAttemptRepository attemptRepository;

    public ExportController(QuizRepository quizRepository, PdfExporter pdfExporter,
                           MoodleExporter moodleExporter, ExcelExporter excelExporter,
                           QuizAttemptRepository attemptRepository) {
        this.quizRepository = quizRepository;
        this.pdfExporter = pdfExporter;
        this.moodleExporter = moodleExporter;
        this.excelExporter = excelExporter;
        this.attemptRepository = attemptRepository;
    }

    @GetMapping("/quiz/{id}/export/pdf")
    public ResponseEntity<byte[]> exportPdf(@PathVariable Long id) {
        Quiz quiz = quizRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Quiz introuvable"));

        byte[] pdf = pdfExporter.export(quiz);

        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=quiz_" + id + ".pdf")
                .contentType(MediaType.APPLICATION_PDF)
                .body(pdf);
    }

    @GetMapping("/quiz/{id}/export/moodle")
    public ResponseEntity<String> exportMoodle(@PathVariable Long id) {
        Quiz quiz = quizRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Quiz introuvable"));

        String gift = moodleExporter.exportToGift(quiz);

        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=quiz_" + id + ".gift")
                .contentType(MediaType.TEXT_PLAIN)
                .body(gift);
    }

    @GetMapping("/export/quiz/{id}/excel")
    public ResponseEntity<byte[]> exportExcel(@PathVariable Long id) throws IOException {
        Quiz quiz = quizRepository.findById(id).orElseThrow(() -> new RuntimeException("Quiz introuvable"));
        List<QuizAttempt> attempts = attemptRepository.findByQuizIdOrderByCompletedAtDesc(id);
        byte[] excel = excelExporter.exportResults(attempts, quiz.getTitle());
        return ResponseEntity.ok()
                .header("Content-Disposition", "attachment; filename=resultats_" + quiz.getId() + ".xlsx")
                .contentType(MediaType.APPLICATION_OCTET_STREAM)
                .body(excel);
    }
}
