package com.morningleaf.mvc.controller;

import com.morningleaf.mvc.entity.account.Account;
import com.morningleaf.mvc.service.account.AuthService;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

/** Exposes the logged-in {@link Account} as {@code currentUser} to all Thymeleaf views (master layout). */
@ControllerAdvice
public class CurrentUserAdvice {

    private final AuthService authService;

    public CurrentUserAdvice(AuthService authService) {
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
}
