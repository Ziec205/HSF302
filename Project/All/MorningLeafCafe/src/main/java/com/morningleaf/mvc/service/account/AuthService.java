package com.morningleaf.mvc.service.account;

import com.morningleaf.mvc.dto.account.request.RegisterDTO;
import com.morningleaf.mvc.entity.account.Account;

import java.util.Optional;

/** Authentication service for customer registration, SMTP email verification, and Google OAuth2 sign-in. */
public interface AuthService {

    /** Finds an account by username (used to expose logged-in user info to shared layout). */
    Optional<Account> findByUsername(String username);

    /**
     * Registers a new CUSTOMER account and dispatches an SMTP verification email.
     *
     * @param dto validated registration form data
     * @return true if the verification email was sent via SMTP, false if logged locally (SMTP unconfigured)
     */
    boolean registerCustomer(RegisterDTO dto);

    /**
     * Verifies an account using the emailed verification token.
     *
     * @param token verification token from email link
     * @return the verified Account
     */
    Account verifyEmail(String token);

    /**
     * Regenerates a verification token and resends the verification email.
     *
     * @param email account email address
     * @return true if sent via SMTP, false if logged locally
     */
    boolean resendVerificationEmail(String email);

    /**
     * Finds or provisions a CUSTOMER account for a Google OAuth2 user.
     *
     * @param email    verified Google email
     * @param fullName display name from Google profile
     * @return persisted Account entity
     */
    Account findOrCreateGoogleAccount(String email, String fullName);
}
