package com.morningleaf.mvc.controller;

import com.morningleaf.mvc.dto.account.RegisterDTO;
import com.morningleaf.mvc.entity.account.Account;
import com.morningleaf.mvc.exception.BusinessException;
import com.morningleaf.mvc.service.account.AuthService;
import jakarta.validation.Valid;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/**
 * Handles login, customer self-registration (BR04), and SMTP email
 * verification.
 */
@Controller
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @ModelAttribute("currentUser")
    public Account currentUser(Authentication authentication) {
        if (authentication == null
                || !authentication.isAuthenticated()
                || authentication instanceof AnonymousAuthenticationToken) {
            return null;
        }
        return authService.findByUsername(authentication.getName()).orElse(null);
    }

    @GetMapping("/login")
    public String loginPage(Model model) {
        model.addAttribute("activeNav", "login");
        return "auth/login";
    }

    @GetMapping("/register")
    public String registerPage(Model model) {
        model.addAttribute("activeNav", "register");
        if (!model.containsAttribute("registerForm")) {
            model.addAttribute("registerForm", new RegisterDTO());
        }
        return "auth/register";
    }

    @PostMapping("/register")
    public String register(
            @Valid @ModelAttribute("registerForm") RegisterDTO registerForm,
            BindingResult bindingResult,
            Model model,
            RedirectAttributes redirectAttributes) {
        if (bindingResult.hasErrors()) {
            return "auth/register";
        }
        try {
            boolean emailSent = authService.registerCustomer(registerForm);
            if (emailSent) {
                redirectAttributes.addFlashAttribute(
                        "success",
                        "Account created! Please check your email inbox to verify your account before signing in.");
            } else {
                redirectAttributes.addFlashAttribute(
                        "info",
                        "Account created! SMTP is not configured locally — check the server console log for your verification link.");
            }
            return "redirect:/login";
        } catch (BusinessException ex) {
            model.addAttribute("error", ex.getMessage());
            return "auth/register";
        }
    }

    @GetMapping("/verify-email")
    public String verifyEmail(@RequestParam(name = "token", required = false) String token,
            RedirectAttributes redirectAttributes) {
        try {
            authService.verifyEmail(token);
            redirectAttributes.addFlashAttribute(
                    "success",
                    "Email verified successfully! You can now sign in to Morning Leaf Cafe.");
        } catch (BusinessException ex) {
            redirectAttributes.addFlashAttribute("error", ex.getMessage());
        }
        return "redirect:/login";
    }

    @PostMapping("/resend-verification")
    public String resendVerification(@RequestParam("email") String email,
            RedirectAttributes redirectAttributes) {
        try {
            boolean emailSent = authService.resendVerificationEmail(email);
            if (emailSent) {
                redirectAttributes.addFlashAttribute(
                        "success",
                        "A new verification email has been sent. Please check your inbox.");
            } else {
                redirectAttributes.addFlashAttribute(
                        "info",
                        "Verification link regenerated! SMTP is not configured locally — check the server console log.");
            }
            return "redirect:/login";
        } catch (BusinessException ex) {
            redirectAttributes.addFlashAttribute("error", ex.getMessage());
            return "redirect:/login?unverified";
        }
    }
}
