package com.quizforge.controller;

import com.quizforge.model.InviteCode;
import com.quizforge.model.Role;
import com.quizforge.repository.InviteCodeRepository;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.security.Principal;
import java.time.LocalDateTime;

@Controller
@RequestMapping("/admin")
public class AdminController {

    private final InviteCodeRepository inviteCodeRepository;

    public AdminController(InviteCodeRepository inviteCodeRepository) {
        this.inviteCodeRepository = inviteCodeRepository;
    }

    @GetMapping("/invite-codes")
    public String inviteCodes(Model model) {
        model.addAttribute("codes", inviteCodeRepository.findAllByOrderByCreatedAtDesc());
        return "admin-invite-codes";
    }

    @PostMapping("/invite-codes/generate")
    public String generateCodes(@RequestParam(defaultValue = "1") int count,
                                @RequestParam(defaultValue = "30") int expirationDays,
                                @RequestParam(defaultValue = "TEACHER") String targetRole,
                                Principal principal,
                                RedirectAttributes redirectAttributes) {
        Role role;
        try {
            role = Role.valueOf(targetRole);
        } catch (IllegalArgumentException e) {
            role = Role.TEACHER;
        }

        for (int i = 0; i < count; i++) {
            InviteCode code = new InviteCode();
            code.setTargetRole(role);
            code.setCreatedBy(principal.getName());
            code.setExpiresAt(LocalDateTime.now().plusDays(expirationDays));
            inviteCodeRepository.save(code);
        }

        redirectAttributes.addFlashAttribute("success",
                count + " code(s) d'invitation genere(s) avec succes!");
        return "redirect:/admin/invite-codes";
    }
}
