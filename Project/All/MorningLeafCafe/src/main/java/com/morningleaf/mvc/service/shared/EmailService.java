package com.morningleaf.mvc.service.shared;

import java.math.BigDecimal;

public interface EmailService {

    
    boolean sendVerificationEmail(String toEmail, String fullName, String verificationLink);

    
    void sendStaffBranchTransferEmail(String toEmail, String fullName, String closedBranchName, String reason,
                                      String targetBranchName, String targetAddress, String targetHours);

    
    void sendStaffAccountLockedOnBranchCloseEmail(String toEmail, String fullName, String roleLabel,
                                                  String closedBranchName, String reason, int graceDays);

    
    void sendBranchRestoredAccountUnlockedEmail(String toEmail, String fullName, String roleLabel, String branchName);

    
    void sendOrderCancelledByBranchCloseEmail(String toEmail, String fullName, String orderCode, String branchName,
                                              String reason, BigDecimal refundAmount, boolean hasCompensationVoucher);

    
    void sendRecurringOrderStoppedByBranchCloseEmail(String toEmail, String fullName, String branchName,
                                                     String reason, int stoppedPlanCount);
}
