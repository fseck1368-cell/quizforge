package com.quizforge.controller;

import com.quizforge.model.Question;
import com.quizforge.service.RevisionService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.List;

@Controller
public class RevisionController {

    private final RevisionService revisionService;

    public RevisionController(RevisionService revisionService) {
        this.revisionService = revisionService;
    }

    @GetMapping("/revision/quiz/{id}")
    public String revisionByQuiz(@PathVariable Long id, Model model) {
        List<Question> failedQuestions = revisionService.getFailedQuestions(id);
        model.addAttribute("questions", failedQuestions);
        model.addAttribute("mode", "quiz");
        model.addAttribute("quizId", id);
        return "revision";
    }

    @GetMapping("/revision/student")
    public String revisionByStudent(@RequestParam String name, Model model) {
        List<Question> failedQuestions = revisionService.getFailedQuestionsForStudent(name);
        model.addAttribute("questions", failedQuestions);
        model.addAttribute("mode", "student");
        model.addAttribute("studentName", name);
        return "revision";
    }
}
