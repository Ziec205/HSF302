package com.morningleaf.mvc.controller.auth;

import com.morningleaf.mvc.dto.account.request.RegisterDTO;
import com.morningleaf.mvc.entity.account.Account;
import com.morningleaf.mvc.exception.BusinessException;
import com.morningleaf.mvc.service.account.AuthService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.List;

/**
 * Handles login, customer self-registration (BR04), SMTP email verification,
 * and global {@code currentUser} model exposure.
 */
@Controller
@ControllerAdvice
public class AuthController {

    private final AuthService authService;
    private final HttpSessionSecurityContextRepository securityContextRepository =
            new HttpSessionSecurityContextRepository();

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
    public String loginPage() {
        return "auth/login";
    }

    @GetMapping("/register")
    public String registerPage(Model model) {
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
            redirectAttributes.addFlashAttribute("registeredEmail", registerForm.getEmail());
            if (emailSent) {
                redirectAttributes.addFlashAttribute(
                        "success",
                        "Đã tạo tài khoản! Liên kết xác minh đã được gửi đến email của bạn.");
            } else {
                redirectAttributes.addFlashAttribute(
                        "info",
                        "Đã tạo tài khoản! Máy này chưa cấu hình gửi email, hãy xem liên kết xác minh trong log của server.");
            }
            return "redirect:/verify-pending";
        } catch (BusinessException ex) {
            model.addAttribute("error", ex.getMessage());
            return "auth/register";
        }
    }

    @GetMapping("/verify-pending")
    public String verifyPendingPage() {
        return "auth/verify-pending";
    }

    @GetMapping("/verify-email")
    public String verifyEmail(
            @RequestParam(name = "token", required = false) String token,
            HttpServletRequest request,
            HttpServletResponse response,
            RedirectAttributes redirectAttributes) {
        try {
            Account verifiedAccount = authService.verifyEmail(token);
            autoSignIn(verifiedAccount, request, response);
            redirectAttributes.addFlashAttribute(
                    "success",
                    "Chào mừng bạn đến với Morning Leaf Cafe, " + verifiedAccount.getFullName() + "! Email của bạn đã được xác minh.");
            return "redirect:/";
        } catch (BusinessException ex) {
            redirectAttributes.addFlashAttribute("error", ex.getMessage());
            return "redirect:/verify-pending";
        }
    }

    @PostMapping("/resend-verification")
    public String resendVerification(
            @RequestParam("email") String email,
            RedirectAttributes redirectAttributes) {
        try {
            boolean emailSent = authService.resendVerificationEmail(email);
            redirectAttributes.addFlashAttribute("registeredEmail", email);
            if (emailSent) {
                redirectAttributes.addFlashAttribute(
                        "success",
                        "Đã gửi liên kết xác minh mới. Vui lòng kiểm tra hộp thư.");
            } else {
                redirectAttributes.addFlashAttribute(
                        "info",
                        "Verification link regenerated! SMTP is not configured locally — check the server console log.");
            }
            return "redirect:/verify-pending";
        } catch (BusinessException ex) {
            redirectAttributes.addFlashAttribute("error", ex.getMessage());
            redirectAttributes.addFlashAttribute("registeredEmail", email);
            return "redirect:/verify-pending";
        }
    }

    private void autoSignIn(Account account, HttpServletRequest request, HttpServletResponse response) {
        if (account.isLocked()) {
            return;
        }
        Authentication auth = UsernamePasswordAuthenticationToken.authenticated(
                account.getUsername(),
                null,
                List.of(new SimpleGrantedAuthority("ROLE_" + account.getRole().name())));
        SecurityContext context = SecurityContextHolder.createEmptyContext();
        context.setAuthentication(auth);
        SecurityContextHolder.setContext(context);
        securityContextRepository.saveContext(context, request, response);
    }
}
