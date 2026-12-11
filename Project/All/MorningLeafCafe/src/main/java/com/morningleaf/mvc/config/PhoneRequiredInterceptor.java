package com.morningleaf.mvc.config;

import com.morningleaf.mvc.entity.account.Account;
import com.morningleaf.mvc.service.account.AuthService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

import java.io.IOException;
import java.util.Optional;

/**
 * Ensures any signed-in user without a phone number (e.g. first-time Google OAuth2 sign-in)
 * completes their phone number on the profile page before using the rest of the application.
 */
@Component
public class PhoneRequiredInterceptor implements HandlerInterceptor {

    private final AuthService authService;

    public PhoneRequiredInterceptor(AuthService authService) {
        this.authService = authService;
    }

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) throws IOException {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null
                || !authentication.isAuthenticated()
                || authentication instanceof AnonymousAuthenticationToken) {
            return true;
        }

        Optional<Account> accountOpt = authService.findByUsername(authentication.getName());
        if (accountOpt.isEmpty()) {
            return true;
        }

        Account account = accountOpt.get();
        if (account.getPhone() == null || account.getPhone().isBlank()) {
            response.sendRedirect(request.getContextPath() + "/profile?tab=info&phoneRequired=true");
            return false;
        }
        return true;
    }
}
