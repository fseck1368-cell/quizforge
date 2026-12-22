package com.quizforge.controller;

import com.quizforge.dto.GenerateRequest;
import com.quizforge.model.Quiz;
import com.quizforge.service.DocumentExtractor;
import com.quizforge.service.MoodleImportService;
import com.quizforge.service.QuizGenerationService;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.nio.charset.StandardCharsets;
import java.security.Principal;

@Controller
public class DocumentController {

    private final DocumentExtractor documentExtractor;
    private final QuizGenerationService generationService;
    private final MoodleImportService moodleImportService;

    public DocumentController(DocumentExtractor documentExtractor, QuizGenerationService generationService,
                              MoodleImportService moodleImportService) {
        this.documentExtractor = documentExtractor;
        this.generationService = generationService;
        this.moodleImportService = moodleImportService;
    }

    @PostMapping("/upload")
    public String uploadDocument(
            @RequestParam("file") MultipartFile file,
            @ModelAttribute GenerateRequest request,
            Principal principal,
            RedirectAttributes redirectAttributes) {
        try {
            String extractedText = documentExtractor.extractText(file);
            request.setSourceText(extractedText);

            Quiz quiz = generationService.generateQuiz(request);
            if (principal != null) {
                quiz.setCreatedBy(principal.getName());
            }
            return "redirect:/quiz/" + quiz.getId();
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("error", "Erreur: " + e.getMessage());
            return "redirect:/";
        }
    }

    @PostMapping("/import/moodle")
    public String importMoodle(@RequestParam("file") MultipartFile file,
                               @RequestParam String subject,
                               RedirectAttributes redirectAttributes) {
        try {
            String content = new String(file.getBytes(), StandardCharsets.UTF_8);
            Quiz quiz = moodleImportService.importGift(content, subject);
            redirectAttributes.addFlashAttribute("success", "Import Moodle reussi! " + quiz.getQuestions().size() + " questions importees.");
            return "redirect:/quiz/" + quiz.getId();
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("error", "Erreur import: " + e.getMessage());
            return "redirect:/";
        }
    }
}
