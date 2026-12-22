package com.quizforge.controller;

import com.quizforge.model.*;
import com.quizforge.repository.QuizAssignmentRepository;
import com.quizforge.repository.QuizAttemptRepository;
import com.quizforge.repository.QuizRepository;
import com.quizforge.repository.UserRepository;
import com.quizforge.service.FeedbackService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

import java.security.Principal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;

@Controller
public class ExamController {

    private final QuizRepository quizRepository;
    private final QuizAttemptRepository attemptRepository;
    private final QuizAssignmentRepository assignmentRepository;
    private final UserRepository userRepository;
    private final FeedbackService feedbackService;

    public ExamController(QuizRepository quizRepository, QuizAttemptRepository attemptRepository,
                          QuizAssignmentRepository assignmentRepository, UserRepository userRepository,
                          FeedbackService feedbackService) {
        this.quizRepository = quizRepository;
        this.attemptRepository = attemptRepository;
        this.assignmentRepository = assignmentRepository;
        this.userRepository = userRepository;
        this.feedbackService = feedbackService;
    }

    @GetMapping("/exam/{id}")
    public String startExam(@PathVariable Long id, Model model, Principal principal) {
        Quiz quiz = quizRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Quiz introuvable"));

        boolean alreadyPassed = false;
        if (principal != null) {
            User user = userRepository.findByUsername(principal.getName()).orElse(null);
            if (user != null && user.getRole() == Role.STUDENT) {
                List<QuizAttempt> existing = attemptRepository.findByQuizIdAndStudentName(id, user.getUsername());
                if (!existing.isEmpty()) {
                    alreadyPassed = true;
                    model.addAttribute("attempt", existing.get(0));
                }
                model.addAttribute("studentUsername", user.getUsername());
            }
        }

        model.addAttribute("alreadyPassed", alreadyPassed);
        model.addAttribute("quiz", quiz);
        model.addAttribute("maxAttempts", quiz.getMaxAttempts());
        return "exam";
    }

    @GetMapping("/exam/share/{token}")
    public String startExamByToken(@PathVariable String token, Model model) {
        Quiz quiz = quizRepository.findByShareToken(token)
                .orElseThrow(() -> new RuntimeException("Quiz introuvable"));
        model.addAttribute("quiz", quiz);
        model.addAttribute("maxAttempts", quiz.getMaxAttempts());
        return "exam";
    }

    @PostMapping("/exam/{id}/check-attempts")
    @ResponseBody
    public Map<String, Object> checkAttempts(@PathVariable Long id, @RequestBody Map<String, String> body) {
        String studentName = body.get("studentName");
        quizRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Quiz introuvable"));

        List<QuizAttempt> attempts = attemptRepository.findByQuizIdAndStudentName(id, studentName);

        if (!attempts.isEmpty()) {
            return Map.of("allowed", false, "message", "Vous avez déjà passé cet examen. Une seule tentative est autorisée.");
        }
        return Map.of("allowed", true, "remaining", 1);
    }

    @PostMapping("/exam/{id}/shuffled")
    @ResponseBody
    public Map<String, Object> getShuffledQuiz(@PathVariable Long id) {
        Quiz quiz = quizRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Quiz introuvable"));

        List<Question> questions = new ArrayList<>(quiz.getQuestions());
        if (quiz.isShuffleQuestions()) {
            Collections.shuffle(questions);
        }

        List<Map<String, Object>> shuffledQuestions = new ArrayList<>();
        for (Question q : questions) {
            List<Answer> answers = new ArrayList<>(q.getAnswers());
            if (quiz.isShuffleAnswers()) {
                Collections.shuffle(answers);
            }
            List<Map<String, Object>> answerList = new ArrayList<>();
            for (Answer a : answers) {
                answerList.add(Map.of("id", a.getId(), "text", a.getText()));
            }
            shuffledQuestions.add(Map.of(
                "id", q.getId(),
                "text", q.getText(),
                "bloomLevel", q.getBloomLevel().name(),
                "answers", answerList
            ));
        }

        return Map.of("questions", shuffledQuestions);
    }

    @PostMapping("/exam/{id}/submit")
    @ResponseBody
    public ExamResult submitExam(@PathVariable Long id, @RequestBody ExamSubmission submission,
                                 Principal principal, HttpServletRequest request) {
        Quiz quiz = quizRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Quiz introuvable"));

        List<QuizAttempt> existing = attemptRepository.findByQuizIdAndStudentName(id, submission.studentName());
        if (!existing.isEmpty()) {
            throw new RuntimeException("Vous avez deja passe cet examen. Une seule tentative est autorisee.");
        }

        QuizAttempt attempt = new QuizAttempt();
        attempt.setQuiz(quiz);
        attempt.setStudentName(submission.studentName());
        attempt.setTotalQuestions(quiz.getQuestions().size());
        attempt.setTimeSpentSeconds(submission.timeSpentSeconds());
        attempt.setCompletedAt(LocalDateTime.now());

        // Lier au User si connecte
        if (principal != null) {
            userRepository.findByUsername(principal.getName()).ifPresent(attempt::setUser);
        }

        // Recuperer l'email depuis l'assignment ou la soumission
        String email = submission.studentEmail();
        if (email == null || email.isBlank()) {
            assignmentRepository.findByQuizId(id).stream()
                    .filter(a -> submission.studentName().equals(a.getStudentUsername()))
                    .findFirst()
                    .ifPresent(a -> attempt.setStudentEmail(a.getStudentEmail()));
        } else {
            attempt.setStudentEmail(email);
        }

        int score = 0;
        int totalPoints = 0;
        for (int i = 0; i < quiz.getQuestions().size(); i++) {
            Question question = quiz.getQuestions().get(i);
            totalPoints += question.getPoints();
            Long selectedAnswerId = submission.answers().size() > i ? submission.answers().get(i) : null;

            AttemptAnswer attemptAnswer = new AttemptAnswer();
            attemptAnswer.setQuestion(question);

            if (selectedAnswerId != null) {
                Answer selectedAnswer = question.getAnswers().stream()
                        .filter(a -> a.getId().equals(selectedAnswerId))
                        .findFirst().orElse(null);
                attemptAnswer.setSelectedAnswer(selectedAnswer);
                if (selectedAnswer != null && selectedAnswer.isCorrect()) {
                    score += question.getPoints();
                    attemptAnswer.setCorrect(true);
                }
            }
            attempt.addAttemptAnswer(attemptAnswer);
        }

        attempt.setScore(score);
        attempt.setTotalQuestions(totalPoints);
        attemptRepository.save(attempt);

        // Invalider la session de l'etudiant apres soumission
        if (principal != null) {
            User user = userRepository.findByUsername(principal.getName()).orElse(null);
            if (user != null && user.getRole() == Role.STUDENT) {
                request.getSession().setAttribute("examCompleted_" + id, attempt.getId());
            }
        }

        double percentage = totalPoints > 0 ? (double) score / totalPoints * 100 : 0;
        return new ExamResult(attempt.getId(), score, totalPoints, percentage, attempt.getTimeSpentSeconds());
    }

    @GetMapping("/exam/{id}/results/{attemptId}")
    public String viewResults(@PathVariable Long id, @PathVariable Long attemptId, Model model) {
        Quiz quiz = quizRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Quiz introuvable"));
        QuizAttempt attempt = attemptRepository.findById(attemptId)
                .orElseThrow(() -> new RuntimeException("Tentative introuvable"));
        model.addAttribute("quiz", quiz);
        model.addAttribute("attempt", attempt);
        return "exam-results";
    }

    @PostMapping("/exam/feedback")
    @ResponseBody
    public Map<String, String> getFeedback(@RequestBody FeedbackRequest request) {
        Quiz quiz = quizRepository.findById(request.quizId())
                .orElseThrow(() -> new RuntimeException("Quiz introuvable"));
        Question question = quiz.getQuestions().get(request.questionIndex());
        Answer selected = question.getAnswers().stream()
                .filter(a -> a.getId().equals(request.selectedAnswerId()))
                .findFirst().orElseThrow();

        String feedback = feedbackService.generateFeedback(question, selected);
        return Map.of("feedback", feedback);
    }

    public record ExamSubmission(String studentName, String studentEmail, List<Long> answers, long timeSpentSeconds) {}
    public record ExamResult(Long attemptId, int score, int total, double percentage, long timeSpentSeconds) {}
    public record FeedbackRequest(Long quizId, int questionIndex, Long selectedAnswerId) {}
}
