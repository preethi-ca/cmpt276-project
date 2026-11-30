package com.cmpt276.project.controller;

import com.cmpt276.project.service.PasswordResetService;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import org.springframework.session.FindByIndexNameSessionRepository;
import org.springframework.session.Session;
import org.springframework.security.core.context.SecurityContextHolder;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

@Controller
public class PasswordResetController {

    private final PasswordResetService passwordResetService;

    private final FindByIndexNameSessionRepository<? extends Session> sessionRepository;

    public PasswordResetController(
            PasswordResetService passwordResetService,
            FindByIndexNameSessionRepository<? extends Session> sessionRepository) {
        this.passwordResetService = passwordResetService;
        this.sessionRepository = sessionRepository;
    }

    @GetMapping("/forgot-password")
    public String showForgotPasswordPage() {
        return "forgot-password";
    }

    @PostMapping("/forgot-password")
    public String requestPasswordReset(
            @RequestParam String email) {

        passwordResetService.requestPasswordReset(email);

        return "redirect:/forgot-password?sent";
    }

    @GetMapping("/reset-password")
    public String showResetPasswordPage(
            @RequestParam(required = false) String token,
            Model model,
            HttpServletResponse response) {

        response.setHeader("Referrer-Policy", "no-referrer");
        response.setHeader("Cache-Control", "no-store");

        model.addAttribute("token", token);
        model.addAttribute("validToken",
                passwordResetService.isTokenValid(token));

        return "reset-password";
    }

    @PostMapping("/reset-password")
    public String resetPassword(
            @RequestParam String token,
            @RequestParam String newPassword,
            @RequestParam String confirmPassword,
            HttpServletRequest request,
            Model model,
            HttpServletResponse response) {

        response.setHeader("Referrer-Policy", "no-referrer");
        response.setHeader("Cache-Control", "no-store");

        try {
            String email = passwordResetService.resetPassword(
                    token, newPassword, confirmPassword);

            HttpSession currentSession = request.getSession(false);
            if (currentSession != null) {
                currentSession.invalidate();
            }

            SecurityContextHolder.clearContext();

            sessionRepository.findByPrincipalName(email)
                    .keySet()
                    .forEach(sessionRepository::deleteById);

            return "redirect:/login?passwordReset";

        } catch (IllegalArgumentException exception) {

            model.addAttribute("error", exception.getMessage());
            model.addAttribute("token", token);
            model.addAttribute("validToken",
                    passwordResetService.isTokenValid(token));

            return "reset-password";
        }
    }
}
