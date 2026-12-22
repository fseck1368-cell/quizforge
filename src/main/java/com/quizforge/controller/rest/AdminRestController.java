package com.quizforge.controller.rest;

import com.quizforge.model.InviteCode;
import com.quizforge.model.Role;
import com.quizforge.repository.InviteCodeRepository;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/admin")
@Tag(name = "Administration", description = "Endpoints d'administration : gestion des codes d'invitation (acces reserve aux administrateurs)")
public class AdminRestController {

    private final InviteCodeRepository inviteCodeRepository;

    public AdminRestController(InviteCodeRepository inviteCodeRepository) {
        this.inviteCodeRepository = inviteCodeRepository;
    }

    @Operation(summary = "Lister les codes d'invitation", description = "Retourne la liste de tous les codes d'invitation tries par date de creation decroissante")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Liste des codes d'invitation retournee avec succes"),
            @ApiResponse(responseCode = "403", description = "Acces refuse - role administrateur requis")
    })
    @GetMapping("/invite-codes")
    public ResponseEntity<?> getInviteCodes() {
        return ResponseEntity.ok(inviteCodeRepository.findAllByOrderByCreatedAtDesc());
    }

    @Operation(summary = "Generer des codes d'invitation", description = "Genere un ou plusieurs codes d'invitation pour le role specifie avec une duree d'expiration configurable")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Codes d'invitation generes avec succes"),
            @ApiResponse(responseCode = "403", description = "Acces refuse - role administrateur requis")
    })
    @PostMapping("/invite-codes/generate")
    public ResponseEntity<?> generateCodes(@RequestBody Map<String, Object> body, Authentication auth) {
        int count = body.containsKey("count") ? ((Number) body.get("count")).intValue() : 1;
        int expirationDays = body.containsKey("expirationDays") ? ((Number) body.get("expirationDays")).intValue() : 30;
        String targetRole = body.containsKey("targetRole") ? body.get("targetRole").toString() : "TEACHER";

        Role role;
        try {
            role = Role.valueOf(targetRole);
        } catch (IllegalArgumentException e) {
            role = Role.TEACHER;
        }

        List<InviteCode> generated = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            InviteCode code = new InviteCode();
            code.setTargetRole(role);
            code.setCreatedBy(auth.getName());
            code.setExpiresAt(LocalDateTime.now().plusDays(expirationDays));
            generated.add(inviteCodeRepository.save(code));
        }

        return ResponseEntity.ok(Map.of("generated", generated, "count", count));
    }
}
