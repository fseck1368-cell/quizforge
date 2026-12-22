package com.quizforge.controller.rest;

import com.quizforge.dto.GenerateRequest;
import com.quizforge.model.Quiz;
import com.quizforge.model.QuizAssignment;
import com.quizforge.model.Role;
import com.quizforge.model.User;
import com.quizforge.repository.QuizAssignmentRepository;
import com.quizforge.repository.QuizRepository;
import com.quizforge.repository.UserRepository;
import com.quizforge.service.EmailService;
import com.quizforge.service.QuestionRegenerationService;
import com.quizforge.service.QuizDuplicationService;
import com.quizforge.service.QuizGenerationService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/quizzes")
@Tag(name = "Quiz", description = "Endpoints de gestion des quiz : CRUD, generation par IA, duplication, regeneration de questions et partage")
public class QuizRestController {

    private final QuizGenerationService generationService;
    private final QuizRepository quizRepository;
    private final QuizDuplicationService duplicationService;
    private final QuestionRegenerationService regenerationService;
    private final QuizAssignmentRepository assignmentRepository;
    private final UserRepository userRepository;
    private final EmailService emailService;

    public QuizRestController(QuizGenerationService generationService, QuizRepository quizRepository,
                              QuizDuplicationService duplicationService, QuestionRegenerationService regenerationService,
                              QuizAssignmentRepository assignmentRepository, UserRepository userRepository,
                              EmailService emailService) {
        this.generationService = generationService;
        this.quizRepository = quizRepository;
        this.duplicationService = duplicationService;
        this.regenerationService = regenerationService;
        this.assignmentRepository = assignmentRepository;
        this.userRepository = userRepository;
        this.emailService = emailService;
    }

    @Operation(summary = "Lister mes quiz", description = "Retourne les quiz de l'utilisateur connecte. Les professeurs voient leurs quiz crees, les etudiants voient les quiz qui leur sont assignes.")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Liste des quiz retournee avec succes"),
            @ApiResponse(responseCode = "401", description = "Utilisateur non authentifie")
    })
    @GetMapping
    public ResponseEntity<?> getMyQuizzes(Authentication auth) {
        String username = auth.getName();
        User user = userRepository.findByUsername(username).orElse(null);

        if (user != null && user.getRole() == Role.STUDENT) {
            List<Long> quizIds = assignmentRepository.findQuizIdsByStudentUsernameOrEmail(
                    username, user.getEmail());
            List<Quiz> assignedQuizzes = quizIds.isEmpty() ? new ArrayList<>() :
                    quizRepository.findAllById(quizIds);
            return ResponseEntity.ok(assignedQuizzes);
        }

        List<Quiz> quizzes = quizRepository.findByCreatedByOrderByCreatedAtDesc(username);
        return ResponseEntity.ok(quizzes);
    }

    @Operation(summary = "Obtenir un quiz par ID", description = "Retourne les details complets d'un quiz incluant ses questions et reponses")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Quiz retourne avec succes"),
            @ApiResponse(responseCode = "404", description = "Quiz introuvable")
    })
    @GetMapping("/{id}")
    public ResponseEntity<?> getQuiz(
            @Parameter(description = "Identifiant unique du quiz", required = true)
            @PathVariable Long id) {
        return quizRepository.findById(id)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @Operation(summary = "Generer un quiz par IA", description = "Genere automatiquement un quiz QCM a partir d'un sujet, niveau et nombre de questions en utilisant l'intelligence artificielle. Acces reserve aux professeurs et admins.")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Quiz genere avec succes"),
            @ApiResponse(responseCode = "400", description = "Erreur lors de la generation (parametres invalides ou erreur IA)"),
            @ApiResponse(responseCode = "403", description = "Acces refuse - role professeur ou admin requis")
    })
    @PostMapping("/generate")
    public ResponseEntity<?> generate(@Valid @RequestBody GenerateRequest request, Authentication auth) {
        User user = userRepository.findByUsername(auth.getName()).orElse(null);
        if (user == null || user.getRole() == Role.STUDENT) {
            return ResponseEntity.status(403).body(Map.of("error", "Acces reserve aux professeurs et admins"));
        }
        try {
            Quiz quiz = generationService.generateQuiz(request);
            quiz.setCreatedBy(auth.getName());
            quizRepository.save(quiz);
            return ResponseEntity.ok(quiz);
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    @Operation(summary = "Supprimer un quiz", description = "Supprime definitivement un quiz et toutes ses donnees associees. Acces reserve aux professeurs et admins.")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "204", description = "Quiz supprime avec succes"),
            @ApiResponse(responseCode = "403", description = "Acces refuse - role professeur ou admin requis")
    })
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteQuiz(
            @Parameter(description = "Identifiant unique du quiz a supprimer", required = true)
            @PathVariable Long id, Authentication auth) {
        User user = userRepository.findByUsername(auth.getName()).orElse(null);
        if (user == null || user.getRole() == Role.STUDENT) {
            return ResponseEntity.status(403).build();
        }
        quizRepository.deleteById(id);
        return ResponseEntity.noContent().build();
    }

    @Operation(summary = "Dupliquer un quiz", description = "Cree une copie independante d'un quiz existant avec toutes ses questions. Acces reserve aux professeurs et admins.")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Quiz duplique avec succes"),
            @ApiResponse(responseCode = "400", description = "Erreur lors de la duplication"),
            @ApiResponse(responseCode = "403", description = "Acces refuse - role professeur ou admin requis")
    })
    @PostMapping("/{id}/duplicate")
    public ResponseEntity<?> duplicate(
            @Parameter(description = "Identifiant unique du quiz a dupliquer", required = true)
            @PathVariable Long id, Authentication auth) {
        User user = userRepository.findByUsername(auth.getName()).orElse(null);
        if (user == null || user.getRole() == Role.STUDENT) {
            return ResponseEntity.status(403).body(Map.of("error", "Acces reserve aux professeurs et admins"));
        }
        try {
            Quiz copy = duplicationService.duplicate(id);
            copy.setCreatedBy(auth.getName());
            quizRepository.save(copy);
            return ResponseEntity.ok(copy);
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    @Operation(summary = "Regenerer une question", description = "Regenere une question specifique d'un quiz en utilisant l'IA pour obtenir une nouvelle formulation. Acces reserve aux professeurs et admins.")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Question regeneree avec succes, quiz mis a jour retourne"),
            @ApiResponse(responseCode = "400", description = "Erreur lors de la regeneration"),
            @ApiResponse(responseCode = "403", description = "Acces refuse - role professeur ou admin requis")
    })
    @PostMapping("/{id}/regenerate/{questionIndex}")
    public ResponseEntity<?> regenerateQuestion(
            @Parameter(description = "Identifiant unique du quiz", required = true)
            @PathVariable Long id,
            @Parameter(description = "Index de la question a regenerer (commence a 0)", required = true)
            @PathVariable int questionIndex, Authentication auth) {
        User user = userRepository.findByUsername(auth.getName()).orElse(null);
        if (user == null || user.getRole() == Role.STUDENT) {
            return ResponseEntity.status(403).body(Map.of("error", "Acces reserve aux professeurs et admins"));
        }
        try {
            regenerationService.regenerateQuestion(id, questionIndex);
            Quiz quiz = quizRepository.findById(id).orElseThrow();
            return ResponseEntity.ok(quiz);
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    @Operation(summary = "Partager un quiz par email", description = "Envoie un lien d'examen par email a un ou plusieurs etudiants et cree les assignations correspondantes")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Emails envoyes avec succes, nombre d'envois retourne"),
            @ApiResponse(responseCode = "400", description = "Erreur lors de l'envoi (quiz introuvable ou erreur email)")
    })
    @PostMapping("/{id}/share/email")
    public ResponseEntity<?> shareByEmail(
            @Parameter(description = "Identifiant unique du quiz a partager", required = true)
            @PathVariable Long id, @RequestBody Map<String, String> body,
                                          Authentication auth) {
        try {
            Quiz quiz = quizRepository.findById(id)
                    .orElseThrow(() -> new RuntimeException("Quiz introuvable"));

            String emails = body.get("emails");
            String baseUrl = body.getOrDefault("baseUrl", "http://localhost:4200");
            String[] emailList = emails.split("[,;\\s]+");
            int sent = 0;

            for (String email : emailList) {
                String trimmedEmail = email.trim();
                if (trimmedEmail.isEmpty() || !trimmedEmail.contains("@")) continue;

                QuizAssignment assignment = new QuizAssignment();
                assignment.setQuiz(quiz);
                assignment.setStudentEmail(trimmedEmail);
                assignment.setAssignedBy(auth.getName());
                userRepository.findByEmail(trimmedEmail).ifPresent(u ->
                        assignment.setStudentUsername(u.getUsername()));
                assignmentRepository.save(assignment);

                emailService.sendExamLink(trimmedEmail, null, quiz, baseUrl);
                sent++;
            }

            return ResponseEntity.ok(Map.of("sent", sent));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }
}
