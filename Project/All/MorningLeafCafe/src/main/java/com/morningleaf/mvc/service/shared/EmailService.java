package com.morningleaf.mvc.service.shared;

import java.math.BigDecimal;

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

    /** Notifies a staff member asynchronously that their branch closed and they were transferred to another branch. */
    void sendStaffBranchTransferEmail(String toEmail, String fullName, String closedBranchName, String reason,
                                      String targetBranchName, String targetAddress, String targetHours);

    /** Notifies a staff member or manager asynchronously that their branch closed and their account was locked (with grace window). */
    void sendStaffAccountLockedOnBranchCloseEmail(String toEmail, String fullName, String roleLabel,
                                                  String closedBranchName, String reason, int graceDays);

    /** Notifies a staff member or manager asynchronously that their branch was restored within the grace window and their account is unlocked. */
    void sendBranchRestoredAccountUnlockedEmail(String toEmail, String fullName, String roleLabel, String branchName);

    /** Notifies a registered customer asynchronously that their open order was cancelled due to branch closure (with refund & voucher details). */
    void sendOrderCancelledByBranchCloseEmail(String toEmail, String fullName, String orderCode, String branchName,
                                              String reason, BigDecimal refundAmount, boolean hasCompensationVoucher);

    /** Notifies a customer asynchronously that their active recurring order plan(s) at a closing branch were stopped. */
    void sendRecurringOrderStoppedByBranchCloseEmail(String toEmail, String fullName, String branchName,
                                                     String reason, int stoppedPlanCount);
}
