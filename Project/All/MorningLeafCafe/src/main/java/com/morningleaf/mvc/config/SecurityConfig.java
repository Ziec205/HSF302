package com.morningleaf.mvc.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.authentication.LockedException;
import org.springframework.security.authorization.AuthorizationDecision;
import org.springframework.security.authorization.AuthorizationManager;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.core.OAuth2AuthenticationException;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.access.intercept.RequestAuthorizationContext;
import org.springframework.security.web.authentication.AuthenticationFailureHandler;
import org.springframework.security.web.authentication.AuthenticationSuccessHandler;
import org.springframework.security.web.csrf.XorCsrfTokenRequestAttributeHandler;

/**
 * Security layer (Business Plan 10.1): form login, Google OAuth2 login, BCrypt, role check per URL.
 * Branch checks (manager/staff only see their branch) are done in the services.
 */
@Configuration
@EnableWebSecurity
public class SecurityConfig {

    @Bean
    public static PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http, CustomOidcUserService customOidcUserService) throws Exception {
        XorCsrfTokenRequestAttributeHandler csrfHandler = new XorCsrfTokenRequestAttributeHandler();
        csrfHandler.setCsrfRequestAttributeName(null);

        http
                .csrf(csrf -> csrf.csrfTokenRequestHandler(csrfHandler)
                        // PayOS calls the webhook server-to-server: no session, no CSRF token (signature is verified instead)
                        .ignoringRequestMatchers("/payment/payos/webhook"))
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers("/", "/menu", "/menu/**", "/items/**", "/combos/**",
                                "/login", "/register", "/verify-pending", "/verify-email", "/resend-verification",
                                "/oauth2/**", "/login/oauth2/**",
                                "/error", "/error/**", "/favicon.svg", "/css/**", "/js/**", "/images/**", "/videos/**", "/uploads/**").permitAll()
                        .requestMatchers("/payment/payos/webhook").permitAll()
                        .requestMatchers("/admin/**").hasRole("ADMIN")
                        .requestMatchers("/manager/**").hasRole("MANAGER")
                        .requestMatchers("/staff/**").hasAnyRole("STAFF", "MANAGER")
                        .requestMatchers("/cart/**", "/checkout/**", "/payment/**").access(anonymousOrCustomer())
                        .requestMatchers(HttpMethod.GET, "/orders/*", "/orders/*/invoice").access(anonymousOrCustomer())
                        .requestMatchers("/orders/**", "/recurring/**", "/vouchers/**").hasRole("CUSTOMER")
                        .anyRequest().authenticated())
                .formLogin(form -> form
                        .loginPage("/login")
                        .successHandler(roleBasedSuccessHandler())
                        .failureHandler(formLoginFailureHandler())
                        .permitAll())
                .oauth2Login(oauth2 -> oauth2
                        .loginPage("/login")
                        .userInfoEndpoint(userInfo -> userInfo.oidcUserService(customOidcUserService))
                        .successHandler(roleBasedSuccessHandler())
                        .failureHandler(oauth2FailureHandler()))
                .logout(logout -> logout
                        .logoutUrl("/logout")
                        .logoutSuccessUrl("/login?logout")
                        .permitAll())
                .exceptionHandling(ex -> ex.accessDeniedPage("/error/403"));
        return http.build();
    }

    /** Allows guests (anonymous) and registered customers; blocks staff/manager/admin from customer checkout. */
    private AuthorizationManager<RequestAuthorizationContext> anonymousOrCustomer() {
        return (authentication, context) -> {
            var auth = authentication.get();
            boolean allowed = auth == null
                    || auth instanceof AnonymousAuthenticationToken
                    || auth.getAuthorities().stream().anyMatch(a -> "ROLE_CUSTOMER".equals(a.getAuthority()));
            return new AuthorizationDecision(allowed);
        };
    }

    /** Sends each role to its own start page after login. */
    private AuthenticationSuccessHandler roleBasedSuccessHandler() {
        return (request, response, authentication) -> {
            String target = "/";
            for (var a : authentication.getAuthorities()) {
                switch (a.getAuthority()) {
                    case "ROLE_ADMIN" -> target = "/admin";
                    case "ROLE_MANAGER" -> target = "/manager";
                    case "ROLE_STAFF" -> target = "/staff";
                    default -> { }
                }
            }
            response.sendRedirect(request.getContextPath() + target);
        };
    }

    private AuthenticationFailureHandler formLoginFailureHandler() {
        return (request, response, exception) -> {
            String param = "error";
            if (exception instanceof LockedException) {
                param = "locked";
            } else if (exception instanceof DisabledException) {
                param = "unverified";
            }
            response.sendRedirect(request.getContextPath() + "/login?" + param);
        };
    }

    private AuthenticationFailureHandler oauth2FailureHandler() {
        return (request, response, exception) -> {
            String param = "oauthError";
            if (exception instanceof OAuth2AuthenticationException oauthEx
                    && "account_locked".equals(oauthEx.getError().getErrorCode())) {
                param = "locked";
            }
            response.sendRedirect(request.getContextPath() + "/login?" + param);
        };
    }
}
