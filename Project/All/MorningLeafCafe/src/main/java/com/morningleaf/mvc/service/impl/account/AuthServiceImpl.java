package com.morningleaf.mvc.service.impl.account;

import com.morningleaf.mvc.dto.account.RegisterDTO;
import com.morningleaf.mvc.entity.account.Account;
import com.morningleaf.mvc.entity.account.AccountStatus;
import com.morningleaf.mvc.entity.account.Role;
import com.morningleaf.mvc.exception.BusinessException;
import com.morningleaf.mvc.repository.account.AccountRepository;
import com.morningleaf.mvc.service.account.AuthService;
import com.morningleaf.mvc.service.account.EmailService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Locale;
import java.util.Optional;
import java.util.UUID;

/** Handles customer self-registration (BR04), SMTP verification, and Google OAuth2 login. */
@Service
public class AuthServiceImpl implements AuthService {

    private static final int VERIFICATION_HOURS = 24;

    private final AccountRepository accountRepository;
    private final PasswordEncoder passwordEncoder;
    private final EmailService emailService;
    private final String appBaseUrl;

    public AuthServiceImpl(
            AccountRepository accountRepository,
            PasswordEncoder passwordEncoder,
            EmailService emailService,
            @Value("${app.base-url:http://localhost:8080}") String appBaseUrl) {
        this.accountRepository = accountRepository;
        this.passwordEncoder = passwordEncoder;
        this.emailService = emailService;
        this.appBaseUrl = appBaseUrl.endsWith("/") ? appBaseUrl.substring(0, appBaseUrl.length() - 1) : appBaseUrl;
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<Account> findByUsername(String username) {
        if (username == null || username.isBlank()) {
            return Optional.empty();
        }
        return accountRepository.findByUsername(username);
    }

    @Override
    @Transactional
    public boolean registerCustomer(RegisterDTO dto) {
        if (accountRepository.existsByUsername(dto.getUsername())) {
            throw new BusinessException("Username is already taken. Please choose another one.");
        }
        if (accountRepository.existsByEmail(dto.getEmail())) {
            throw new BusinessException("Email is already registered.");
        }
        if (accountRepository.existsByPhone(dto.getPhone())) {
            throw new BusinessException("Phone number is already registered.");
        }

        String token = UUID.randomUUID().toString();
        Account account = new Account();
        account.setUsername(dto.getUsername());
        account.setPassword(passwordEncoder.encode(dto.getPassword()));
        account.setFullName(dto.getFullName());
        account.setEmail(dto.getEmail().toLowerCase(Locale.ROOT));
        account.setPhone(dto.getPhone());
        account.setRole(Role.CUSTOMER);
        account.setStatus(AccountStatus.ACTIVE);
        account.setAuthProvider("LOCAL");
        account.setEmailVerified(false);
        account.setVerificationToken(token);
        account.setVerificationTokenExpiresAt(LocalDateTime.now().plusHours(VERIFICATION_HOURS));
        account.setCreatedAt(LocalDateTime.now());

        accountRepository.save(account);

        String verificationLink = appBaseUrl + "/verify-email?token=" + token;
        return emailService.sendVerificationEmail(account.getEmail(), account.getFullName(), verificationLink);
    }

    @Override
    @Transactional
    public Account verifyEmail(String token) {
        if (token == null || token.isBlank()) {
            throw new BusinessException("Invalid verification link.");
        }
        Account account = accountRepository.findByVerificationToken(token.trim())
                .orElseThrow(() -> new BusinessException("Verification link is invalid or has already been used."));

        if (account.getVerificationTokenExpiresAt() != null
                && account.getVerificationTokenExpiresAt().isBefore(LocalDateTime.now())) {
            throw new BusinessException("Verification link has expired. Please request a new verification email.");
        }

        account.setEmailVerified(true);
        account.setVerificationToken(null);
        account.setVerificationTokenExpiresAt(null);
        return accountRepository.save(account);
    }

    @Override
    @Transactional
    public boolean resendVerificationEmail(String email) {
        if (email == null || email.isBlank()) {
            throw new BusinessException("Please enter your email address.");
        }
        Account account = accountRepository.findByEmail(email.trim().toLowerCase(Locale.ROOT))
                .orElseThrow(() -> new BusinessException("No account found with that email address."));

        if (account.isLocked()) {
            throw new BusinessException("This account is locked. Please contact Morning Leaf Cafe support.");
        }
        if (account.isEmailVerified()) {
            throw new BusinessException("This email is already verified. You can sign in now.");
        }

        String token = UUID.randomUUID().toString();
        account.setVerificationToken(token);
        account.setVerificationTokenExpiresAt(LocalDateTime.now().plusHours(VERIFICATION_HOURS));
        accountRepository.save(account);

        String verificationLink = appBaseUrl + "/verify-email?token=" + token;
        return emailService.sendVerificationEmail(account.getEmail(), account.getFullName(), verificationLink);
    }

    @Override
    @Transactional
    public Account findOrCreateGoogleAccount(String email, String fullName) {
        if (email == null || email.isBlank()) {
            throw new BusinessException("Google account did not provide an email address.");
        }
        String normalizedEmail = email.trim().toLowerCase(Locale.ROOT);
        var existing = accountRepository.findByEmail(normalizedEmail);
        if (existing.isPresent()) {
            Account account = existing.get();
            if (!account.isEmailVerified()) {
                account.setEmailVerified(true);
                account.setVerificationToken(null);
                account.setVerificationTokenExpiresAt(null);
                accountRepository.save(account);
            }
            return account;
        }

        Account account = new Account();
        account.setUsername(generateUniqueUsername(normalizedEmail));
        account.setPassword(passwordEncoder.encode(UUID.randomUUID().toString()));
        account.setFullName(resolveFullName(fullName, normalizedEmail));
        account.setEmail(normalizedEmail);
        account.setPhone(null);
        account.setRole(Role.CUSTOMER);
        account.setStatus(AccountStatus.ACTIVE);
        account.setAuthProvider("GOOGLE");
        account.setEmailVerified(true);
        account.setCreatedAt(LocalDateTime.now());
        return accountRepository.save(account);
    }

    private String generateUniqueUsername(String email) {
        String prefix = email.substring(0, email.indexOf('@'))
                .replaceAll("[^a-zA-Z0-9_.]", "");
        if (prefix.length() < 4) {
            prefix = (prefix + "user").substring(0, 4);
        }
        if (prefix.length() > 40) {
            prefix = prefix.substring(0, 40);
        }
        String candidate = prefix;
        int suffix = 1;
        while (accountRepository.existsByUsername(candidate)) {
            candidate = prefix + suffix;
            suffix++;
        }
        return candidate;
    }

    private String resolveFullName(String fullName, String email) {
        if (fullName != null && !fullName.isBlank()) {
            String trimmed = fullName.trim();
            return trimmed.length() > 100 ? trimmed.substring(0, 100) : trimmed;
        }
        return email.substring(0, email.indexOf('@'));
    }
}
