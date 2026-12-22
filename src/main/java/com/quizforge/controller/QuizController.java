package com.quizforge.controller;

import com.quizforge.dto.GenerateRequest;
import com.quizforge.model.Quiz;
import com.quizforge.model.QuizAssignment;
import com.quizforge.model.QuizAttempt;
import com.quizforge.model.User;
import com.quizforge.repository.QuizAssignmentRepository;
import com.quizforge.repository.QuizAttemptRepository;
import com.quizforge.repository.QuizRepository;
import com.quizforge.repository.UserRepository;
import com.quizforge.service.EmailService;
import com.quizforge.service.QuestionRegenerationService;
import com.quizforge.service.QuizDuplicationService;
import com.quizforge.service.QuizGenerationService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import jakarta.servlet.http.HttpServletRequest;
import java.security.Principal;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

@Controller
public class QuizController {

    private final QuizGenerationService generationService;
    private final QuizRepository quizRepository;
    private final QuizDuplicationService duplicationService;
    private final QuestionRegenerationService regenerationService;
    private final QuizAssignmentRepository quizAssignmentRepository;
    private final QuizAttemptRepository quizAttemptRepository;
    private final UserRepository userRepository;
    private final EmailService emailService;

    public QuizController(QuizGenerationService generationService, QuizRepository quizRepository,
                          QuizDuplicationService duplicationService, QuestionRegenerationService regenerationService,
                          QuizAssignmentRepository quizAssignmentRepository, QuizAttemptRepository quizAttemptRepository,
                          UserRepository userRepository, EmailService emailService) {
        this.generationService = generationService;
        this.quizRepository = quizRepository;
        this.duplicationService = duplicationService;
        this.regenerationService = regenerationService;
        this.quizAssignmentRepository = quizAssignmentRepository;
        this.quizAttemptRepository = quizAttemptRepository;
        this.userRepository = userRepository;
        this.emailService = emailService;
    }

    @GetMapping("/")
    public String home(Model model, Principal principal) {
        if (principal != null) {
            User user = userRepository.findByUsername(principal.getName()).orElse(null);

            if (user != null && user.getRole() == com.quizforge.model.Role.STUDENT) {
                // Student: show assigned quizzes + quizzes they've attempted
                List<QuizAssignment> assignments = quizAssignmentRepository.findByStudentUsername(user.getUsername());

                List<Quiz> assignedQuizzes = new ArrayList<>();
                for (QuizAssignment a : assignments) {
                    if (!assignedQuizzes.contains(a.getQuiz())) {
                        assignedQuizzes.add(a.getQuiz());
                    }
                }

                // Also search by email if the student has one
                if (user.getEmail() != null && !user.getEmail().isBlank()) {
                    List<QuizAssignment> emailAssignments = quizAssignmentRepository.findByStudentEmail(user.getEmail());
                    for (QuizAssignment a : emailAssignments) {
                        if (!assignedQuizzes.contains(a.getQuiz())) {
                            assignedQuizzes.add(a.getQuiz());
                        }
                        // Link the assignment to this username for future lookups
                        if (a.getStudentUsername() == null) {
                            a.setStudentUsername(user.getUsername());
                            quizAssignmentRepository.save(a);
                        }
                    }
                }

                List<QuizAttempt> attempts = quizAttemptRepository.findByStudentNameOrderByCompletedAtDesc(user.getUsername());

                // Determiner quels quiz ont deja ete passes
                List<Long> passedQuizIds = attempts.stream()
                        .map(a -> a.getQuiz().getId())
                        .distinct()
                        .collect(Collectors.toList());

                model.addAttribute("assignedQuizzes", assignedQuizzes);
                model.addAttribute("attempts", attempts);
                model.addAttribute("passedQuizIds", passedQuizIds);
                model.addAttribute("isStudent", true);
            } else {
                List<Quiz> quizzes;
                if (user != null && user.getRole() == com.quizforge.model.Role.ADMIN) {
                    // Admin: voit TOUS les quiz
                    quizzes = quizRepository.findAll();
                } else {
                    // Teacher: voit seulement ses propres quiz
                    quizzes = quizRepository.findByCreatedByOrderByCreatedAtDesc(principal.getName());
                }
                model.addAttribute("quizzes", quizzes);
                model.addAttribute("isStudent", false);
            }
        } else {
            model.addAttribute("quizzes", java.util.Collections.emptyList());
            model.addAttribute("isStudent", false);
        }
        if (!model.containsAttribute("request")) {
            model.addAttribute("request", new GenerateRequest());
        }
        return "index";
    }

    @PostMapping("/generate")
    public String generate(@ModelAttribute("request") GenerateRequest request,
                          Principal principal, RedirectAttributes redirectAttributes) {
        try {
            Quiz quiz = generationService.generateQuiz(request);
            quiz.setCreatedBy(principal.getName());
            quizRepository.save(quiz);
            redirectAttributes.addFlashAttribute("success", "QCM genere avec succes!");
            return "redirect:/quiz/" + quiz.getId();
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("error", "Erreur lors de la generation: " + e.getMessage());
            return "redirect:/";
        }
    }

    @GetMapping("/quiz/{id}")
    public String viewQuiz(@PathVariable Long id, Model model) {
        Quiz quiz = quizRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Quiz introuvable"));
        model.addAttribute("quiz", quiz);
        List<QuizAssignment> assignments = quizAssignmentRepository.findByQuizId(id);
        model.addAttribute("assignments", assignments);
        return "quiz";
    }

    @PostMapping("/quiz/{id}/delete")
    public String deleteQuiz(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        quizRepository.deleteById(id);
        redirectAttributes.addFlashAttribute("success", "QCM supprime.");
        return "redirect:/";
    }

    @PostMapping("/quiz/{id}/duplicate")
    public String duplicateQuiz(@PathVariable Long id, Principal principal, RedirectAttributes redirectAttributes) {
        try {
            Quiz copy = duplicationService.duplicate(id);
            copy.setCreatedBy(principal.getName());
            quizRepository.save(copy);
            redirectAttributes.addFlashAttribute("success", "QCM duplique avec succes!");
            return "redirect:/quiz/" + copy.getId();
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("error", "Erreur: " + e.getMessage());
            return "redirect:/quiz/" + id;
        }
    }

    @PostMapping("/quiz/{id}/regenerate/{questionIndex}")
    public String regenerateQuestion(@PathVariable Long id, @PathVariable int questionIndex,
                                     RedirectAttributes redirectAttributes) {
        try {
            regenerationService.regenerateQuestion(id, questionIndex);
            redirectAttributes.addFlashAttribute("success", "Question regeneree!");
            return "redirect:/quiz/" + id;
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("error", "Erreur: " + e.getMessage());
            return "redirect:/quiz/" + id;
        }
    }

    @PostMapping("/quiz/{id}/config")
    public String configureExam(@PathVariable Long id,
                                @RequestParam(required = false) Integer timeLimitMinutes,
                                @RequestParam(required = false) Integer maxAttempts,
                                @RequestParam(required = false) Boolean shuffleQuestions,
                                @RequestParam(required = false) Boolean shuffleAnswers,
                                RedirectAttributes redirectAttributes) {
        Quiz quiz = quizRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Quiz introuvable"));
        quiz.setTimeLimitMinutes(timeLimitMinutes);
        quiz.setMaxAttempts(maxAttempts);
        quiz.setShuffleQuestions(shuffleQuestions != null && shuffleQuestions);
        quiz.setShuffleAnswers(shuffleAnswers != null && shuffleAnswers);
        quizRepository.save(quiz);
        redirectAttributes.addFlashAttribute("success", "Configuration de l'examen mise a jour!");
        return "redirect:/quiz/" + id;
    }

    @PostMapping("/quiz/{id}/share/email")
    public String shareByEmail(@PathVariable Long id,
                               @RequestParam String emails,
                               Principal principal,
                               HttpServletRequest request,
                               RedirectAttributes redirectAttributes) {
        try {
            Quiz quiz = quizRepository.findById(id)
                    .orElseThrow(() -> new RuntimeException("Quiz introuvable"));

            String baseUrl = request.getScheme() + "://" + request.getServerName()
                    + (request.getServerPort() != 80 && request.getServerPort() != 443
                        ? ":" + request.getServerPort() : "");

            String[] emailList = emails.split("[,;\\s]+");
            int sent = 0;

            for (String email : emailList) {
                String trimmedEmail = email.trim();
                if (trimmedEmail.isEmpty() || !trimmedEmail.contains("@")) continue;

                // Create assignment
                QuizAssignment assignment = new QuizAssignment();
                assignment.setQuiz(quiz);
                assignment.setStudentEmail(trimmedEmail);
                assignment.setAssignedBy(principal.getName());

                // Try to find the user by email to set username
                userRepository.findByEmail(trimmedEmail).ifPresent(u ->
                        assignment.setStudentUsername(u.getUsername()));

                quizAssignmentRepository.save(assignment);

                // Send email
                emailService.sendExamLink(trimmedEmail, null, quiz, baseUrl);
                sent++;
            }

            redirectAttributes.addFlashAttribute("success",
                    "Examen partage par email a " + sent + " destinataire(s)!");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("error",
                    "Erreur lors du partage: " + e.getMessage());
        }
        return "redirect:/quiz/" + id;
    }
}
