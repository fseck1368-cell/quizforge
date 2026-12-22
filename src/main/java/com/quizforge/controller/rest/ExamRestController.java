package com.quizforge.controller.rest;

import com.quizforge.model.*;
import com.quizforge.repository.QuizAssignmentRepository;
import com.quizforge.repository.QuizAttemptRepository;
import com.quizforge.repository.QuizRepository;
import com.quizforge.service.FeedbackService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.*;

@RestController
@RequestMapping("/api/exam")
@Tag(name = "Examen", description = "Endpoints d'examen : passation de quiz, soumission de reponses, consultation des resultats et feedback IA")
public class ExamRestController {

    private final QuizRepository quizRepository;
    private final QuizAttemptRepository attemptRepository;
    private final QuizAssignmentRepository assignmentRepository;
    private final FeedbackService feedbackService;

    public ExamRestController(QuizRepository quizRepository, QuizAttemptRepository attemptRepository,
                              QuizAssignmentRepository assignmentRepository, FeedbackService feedbackService) {
        this.quizRepository = quizRepository;
        this.attemptRepository = attemptRepository;
        this.assignmentRepository = assignmentRepository;
        this.feedbackService = feedbackService;
    }

    @Operation(summary = "Obtenir un examen par ID", description = "Retourne les informations d'un quiz pour la passation d'examen, incluant le nombre maximum de tentatives")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Examen retourne avec succes"),
            @ApiResponse(responseCode = "404", description = "Quiz introuvable")
    })
    @GetMapping("/{id}")
    public ResponseEntity<?> getExam(
            @Parameter(description = "Identifiant unique du quiz", required = true)
            @PathVariable Long id) {
        return quizRepository.findById(id)
                .map(quiz -> {
                    Map<String, Object> result = new HashMap<>();
                    result.put("quiz", quiz);
                    result.put("maxAttempts", quiz.getMaxAttempts() != null ? quiz.getMaxAttempts() : 1);
                    return ResponseEntity.ok(result);
                })
                .orElse(ResponseEntity.notFound().build());
    }

    @Operation(summary = "Obtenir un examen par token de partage", description = "Retourne les informations d'un quiz a partir de son token de partage unique (lien envoye par email)")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Examen retourne avec succes"),
            @ApiResponse(responseCode = "404", description = "Token de partage invalide ou quiz introuvable")
    })
    @GetMapping("/share/{token}")
    public ResponseEntity<?> getExamByToken(
            @Parameter(description = "Token unique de partage du quiz", required = true)
            @PathVariable String token) {
        return quizRepository.findByShareToken(token)
                .map(quiz -> {
                    Map<String, Object> result = new HashMap<>();
                    result.put("quiz", quiz);
                    result.put("maxAttempts", quiz.getMaxAttempts() != null ? quiz.getMaxAttempts() : 1);
                    return ResponseEntity.ok(result);
                })
                .orElse(ResponseEntity.notFound().build());
    }

    @Operation(summary = "Verifier les tentatives restantes", description = "Verifie si un etudiant peut encore passer l'examen en fonction du nombre de tentatives deja effectuees")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Statut des tentatives retourne (allowed: true/false)")
    })
    @PostMapping("/{id}/check-attempts")
    public ResponseEntity<?> checkAttempts(
            @Parameter(description = "Identifiant unique du quiz", required = true)
            @PathVariable Long id, @RequestBody Map<String, String> body) {
        String studentName = body.get("studentName");
        List<QuizAttempt> attempts = attemptRepository.findByQuizIdAndStudentName(id, studentName);

        if (!attempts.isEmpty()) {
            return ResponseEntity.ok(Map.of("allowed", false,
                    "message", "Vous avez deja passe cet examen. Une seule tentative est autorisee."));
        }
        return ResponseEntity.ok(Map.of("allowed", true, "remaining", 1));
    }

    @Operation(summary = "Obtenir le quiz melange", description = "Retourne les questions et reponses du quiz dans un ordre aleatoire si le melange est active dans les parametres du quiz")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Questions melangees retournees avec succes"),
            @ApiResponse(responseCode = "404", description = "Quiz introuvable")
    })
    @PostMapping("/{id}/shuffled")
    public ResponseEntity<?> getShuffledQuiz(
            @Parameter(description = "Identifiant unique du quiz", required = true)
            @PathVariable Long id) {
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

        return ResponseEntity.ok(Map.of("questions", shuffledQuestions));
    }

    @Operation(summary = "Soumettre un examen", description = "Soumet les reponses d'un etudiant pour un examen, calcule le score et enregistre la tentative. Une seule tentative par etudiant est autorisee.")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Examen soumis avec succes, score et pourcentage retournes"),
            @ApiResponse(responseCode = "400", description = "Tentative deja effectuee ou quiz introuvable")
    })
    @PostMapping("/{id}/submit")
    public ResponseEntity<?> submitExam(
            @Parameter(description = "Identifiant unique du quiz", required = true)
            @PathVariable Long id, @RequestBody ExamSubmission submission) {
        Quiz quiz = quizRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Quiz introuvable"));

        List<QuizAttempt> existing = attemptRepository.findByQuizIdAndStudentName(id, submission.studentName());
        if (!existing.isEmpty()) {
            return ResponseEntity.badRequest().body(Map.of("error",
                    "Vous avez deja passe cet examen. Une seule tentative est autorisee."));
        }

        QuizAttempt attempt = new QuizAttempt();
        attempt.setQuiz(quiz);
        attempt.setStudentName(submission.studentName());
        attempt.setTotalQuestions(quiz.getQuestions().size());
        attempt.setTimeSpentSeconds(submission.timeSpentSeconds());
        attempt.setCompletedAt(LocalDateTime.now());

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

        double percentage = totalPoints > 0 ? (double) score / totalPoints * 100 : 0;
        return ResponseEntity.ok(Map.of(
                "attemptId", attempt.getId(),
                "score", score,
                "total", totalPoints,
                "percentage", percentage,
                "timeSpentSeconds", attempt.getTimeSpentSeconds()
        ));
    }

    @Operation(summary = "Consulter les resultats d'une tentative", description = "Retourne les resultats detailles d'une tentative d'examen specifique avec le quiz et les reponses")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Resultats retournes avec succes"),
            @ApiResponse(responseCode = "404", description = "Quiz ou tentative introuvable")
    })
    @GetMapping("/{id}/results/{attemptId}")
    public ResponseEntity<?> getResults(
            @Parameter(description = "Identifiant unique du quiz", required = true)
            @PathVariable Long id,
            @Parameter(description = "Identifiant de la tentative", required = true)
            @PathVariable Long attemptId) {
        Quiz quiz = quizRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Quiz introuvable"));
        QuizAttempt attempt = attemptRepository.findById(attemptId)
                .orElseThrow(() -> new RuntimeException("Tentative introuvable"));
        return ResponseEntity.ok(Map.of("quiz", quiz, "attempt", attempt));
    }

    @Operation(summary = "Obtenir un feedback IA", description = "Genere un feedback personnalise par IA pour une reponse incorrecte, expliquant pourquoi la reponse est fausse et guidant vers la bonne reponse")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Feedback genere avec succes"),
            @ApiResponse(responseCode = "400", description = "Erreur lors de la generation du feedback"),
            @ApiResponse(responseCode = "404", description = "Quiz ou question introuvable")
    })
    @PostMapping("/feedback")
    public ResponseEntity<?> getFeedback(@RequestBody FeedbackRequest request) {
        Quiz quiz = quizRepository.findById(request.quizId())
                .orElseThrow(() -> new RuntimeException("Quiz introuvable"));
        Question question = quiz.getQuestions().get(request.questionIndex());
        Answer selected = question.getAnswers().stream()
                .filter(a -> a.getId().equals(request.selectedAnswerId()))
                .findFirst().orElseThrow();

        String feedback = feedbackService.generateFeedback(question, selected);
        return ResponseEntity.ok(Map.of("feedback", feedback));
    }

    public record ExamSubmission(String studentName, String studentEmail, List<Long> answers, long timeSpentSeconds) {}
    public record FeedbackRequest(Long quizId, int questionIndex, Long selectedAnswerId) {}
}
