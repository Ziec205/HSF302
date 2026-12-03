package com.morningleaf.mvc.service.shared;

/** Shared SMTP email service for transactional emails across Morning Leaf Cafe modules. */
public interface EmailService {

    /**
     * Sends an email verification link to a newly registered customer.
     *
     * @param toEmail          recipient email address
     * @param fullName         recipient display name
     * @param verificationLink full URL to verify the account
     * @return true if sent over SMTP, false if SMTP is not configured (link logged to console)
     */
    boolean sendVerificationEmail(String toEmail, String fullName, String verificationLink);
}
