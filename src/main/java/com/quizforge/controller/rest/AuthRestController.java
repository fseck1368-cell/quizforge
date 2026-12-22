package com.quizforge.controller.rest;

import com.quizforge.dto.AuthResponse;
import com.quizforge.dto.LoginRequest;
import com.quizforge.dto.RegisterRequest;
import com.quizforge.model.InviteCode;
import com.quizforge.model.Role;
import com.quizforge.model.User;
import com.quizforge.repository.InviteCodeRepository;
import com.quizforge.repository.UserRepository;
import com.quizforge.security.JwtUtil;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;

import java.util.Map;
import java.util.Optional;

@RestController
@RequestMapping("/api/auth")
@Tag(name = "Authentification", description = "Endpoints d'authentification : connexion, inscription et informations utilisateur")
public class AuthRestController {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final InviteCodeRepository inviteCodeRepository;
    private final JwtUtil jwtUtil;

    public AuthRestController(UserRepository userRepository, PasswordEncoder passwordEncoder,
                              InviteCodeRepository inviteCodeRepository, JwtUtil jwtUtil) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.inviteCodeRepository = inviteCodeRepository;
        this.jwtUtil = jwtUtil;
    }

    @Operation(summary = "Connexion utilisateur", description = "Authentifie un utilisateur avec son nom d'utilisateur et mot de passe, retourne un token JWT")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Connexion reussie, token JWT retourne"),
            @ApiResponse(responseCode = "401", description = "Identifiants invalides")
    })
    @PostMapping("/login")
    public ResponseEntity<?> login(@Valid @RequestBody LoginRequest request) {
        Optional<User> userOpt = userRepository.findByUsername(request.getUsername());
        if (userOpt.isEmpty()) {
            return ResponseEntity.status(401).body(Map.of("error", "Identifiants invalides"));
        }

        User user = userOpt.get();
        if (!passwordEncoder.matches(request.getPassword(), user.getPassword())) {
            return ResponseEntity.status(401).body(Map.of("error", "Identifiants invalides"));
        }

        String token = jwtUtil.generateToken(user.getUsername(), user.getRole());
        return ResponseEntity.ok(new AuthResponse(token, user.getUsername(), user.getRole().name()));
    }

    @Operation(summary = "Inscription utilisateur", description = "Cree un nouveau compte utilisateur. Les professeurs doivent fournir un code d'invitation valide.")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Inscription reussie, token JWT retourne"),
            @ApiResponse(responseCode = "400", description = "Donnees invalides, nom d'utilisateur existant ou code d'invitation invalide")
    })
    @PostMapping("/register")
    public ResponseEntity<?> register(@Valid @RequestBody RegisterRequest request) {
        if (userRepository.existsByUsername(request.getUsername())) {
            return ResponseEntity.badRequest().body(Map.of("error", "Ce nom d'utilisateur existe deja"));
        }

        String password = request.getPassword();
        if (password.length() < 8
                || !password.matches(".*[A-Z].*")
                || !password.matches(".*[a-z].*")
                || !password.matches(".*\\d.*")
                || !password.matches(".*[!@#$%^&*()_+\\-=\\[\\]{};':\"\\\\|,.<>/?].*")) {
            return ResponseEntity.badRequest().body(Map.of("error",
                    "Le mot de passe doit contenir au moins 8 caracteres avec : 1 majuscule, 1 minuscule, 1 chiffre et 1 caractere special"));
        }

        Role assignedRole = Role.STUDENT;
        if ("TEACHER".equals(request.getRole())) {
            if (request.getInviteCode() == null || request.getInviteCode().isBlank()) {
                return ResponseEntity.badRequest().body(Map.of("error", "Code d'invitation professeur requis"));
            }

            Optional<InviteCode> codeOpt = inviteCodeRepository.findByCode(request.getInviteCode().trim().toUpperCase());
            if (codeOpt.isEmpty()) {
                return ResponseEntity.badRequest().body(Map.of("error", "Code d'invitation invalide"));
            }

            InviteCode code = codeOpt.get();
            if (code.isUsed()) {
                return ResponseEntity.badRequest().body(Map.of("error", "Ce code d'invitation a deja ete utilise"));
            }
            if (code.isExpired()) {
                return ResponseEntity.badRequest().body(Map.of("error", "Ce code d'invitation a expire"));
            }
            if (code.getTargetRole() != Role.TEACHER) {
                return ResponseEntity.badRequest().body(Map.of("error", "Ce code n'est pas valide pour le role professeur"));
            }

            assignedRole = Role.TEACHER;
            code.setUsed(true);
            code.setUsedBy(request.getUsername());
            inviteCodeRepository.save(code);
        }

        User user = new User();
        user.setUsername(request.getUsername());
        user.setPassword(passwordEncoder.encode(password));
        user.setEmail(request.getEmail());
        user.setRole(assignedRole);
        userRepository.save(user);

        String token = jwtUtil.generateToken(user.getUsername(), user.getRole());
        return ResponseEntity.ok(new AuthResponse(token, user.getUsername(), user.getRole().name()));
    }

    @Operation(summary = "Obtenir l'utilisateur courant", description = "Retourne les informations du profil de l'utilisateur authentifie a partir du token JWT")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Informations utilisateur retournees avec succes"),
            @ApiResponse(responseCode = "401", description = "Token invalide ou utilisateur introuvable")
    })
    @GetMapping("/me")
    public ResponseEntity<?> getCurrentUser(
            @Parameter(description = "Token JWT au format 'Bearer {token}'", required = true)
            @RequestHeader("Authorization") String authHeader) {
        String token = authHeader.substring(7);
        String username = jwtUtil.getUsername(token);
        User user = userRepository.findByUsername(username).orElse(null);
        if (user == null) {
            return ResponseEntity.status(401).body(Map.of("error", "Utilisateur introuvable"));
        }
        return ResponseEntity.ok(Map.of(
                "id", user.getId(),
                "username", user.getUsername(),
                "email", user.getEmail(),
                "role", user.getRole().name()
        ));
    }
}
