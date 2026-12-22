package com.quizforge.controller;

import com.quizforge.model.InviteCode;
import com.quizforge.model.Role;
import com.quizforge.model.User;
import com.quizforge.repository.InviteCodeRepository;
import com.quizforge.repository.UserRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.Optional;

@Controller
public class AuthController {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final InviteCodeRepository inviteCodeRepository;

    public AuthController(UserRepository userRepository, PasswordEncoder passwordEncoder,
                          InviteCodeRepository inviteCodeRepository) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.inviteCodeRepository = inviteCodeRepository;
    }

    @GetMapping("/login")
    public String login() {
        return "login";
    }

    @GetMapping("/register")
    public String registerForm() {
        return "register";
    }

    @PostMapping("/register")
    public String register(@RequestParam String username, @RequestParam String password,
                          @RequestParam String email, @RequestParam(defaultValue = "STUDENT") String role,
                          @RequestParam(required = false) String inviteCode,
                          RedirectAttributes redirectAttributes) {
        if (userRepository.existsByUsername(username)) {
            redirectAttributes.addFlashAttribute("error", "Ce nom d'utilisateur existe deja");
            return "redirect:/register";
        }

        if (password.length() < 8
                || !password.matches(".*[A-Z].*")
                || !password.matches(".*[a-z].*")
                || !password.matches(".*\\d.*")
                || !password.matches(".*[!@#$%^&*()_+\\-=\\[\\]{};':\"\\\\|,.<>/?].*")) {
            redirectAttributes.addFlashAttribute("error",
                    "Le mot de passe doit contenir au moins 8 caracteres avec : 1 majuscule, 1 minuscule, 1 chiffre et 1 caractere special");
            return "redirect:/register";
        }

        Role assignedRole = Role.STUDENT;
        if ("TEACHER".equals(role)) {
            if (inviteCode == null || inviteCode.isBlank()) {
                redirectAttributes.addFlashAttribute("error", "Code d'invitation professeur requis");
                return "redirect:/register";
            }

            Optional<InviteCode> codeOpt = inviteCodeRepository.findByCode(inviteCode.trim().toUpperCase());
            if (codeOpt.isEmpty()) {
                redirectAttributes.addFlashAttribute("error", "Code d'invitation invalide");
                return "redirect:/register";
            }

            InviteCode code = codeOpt.get();
            if (code.isUsed()) {
                redirectAttributes.addFlashAttribute("error", "Ce code d'invitation a deja ete utilise");
                return "redirect:/register";
            }
            if (code.isExpired()) {
                redirectAttributes.addFlashAttribute("error", "Ce code d'invitation a expire");
                return "redirect:/register";
            }
            if (code.getTargetRole() != Role.TEACHER) {
                redirectAttributes.addFlashAttribute("error", "Ce code n'est pas valide pour le role professeur");
                return "redirect:/register";
            }

            assignedRole = Role.TEACHER;

            // Mark code as used
            code.setUsed(true);
            code.setUsedBy(username);
            inviteCodeRepository.save(code);
        }

        User user = new User();
        user.setUsername(username);
        user.setPassword(passwordEncoder.encode(password));
        user.setEmail(email);
        user.setRole(assignedRole);
        userRepository.save(user);

        redirectAttributes.addFlashAttribute("success", "Compte cree avec succes!");
        return "redirect:/login";
    }
}
