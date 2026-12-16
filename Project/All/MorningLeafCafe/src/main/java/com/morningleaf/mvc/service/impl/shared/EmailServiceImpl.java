package com.morningleaf.mvc.service.impl.shared;

import com.morningleaf.mvc.exception.BusinessException;
import com.morningleaf.mvc.service.shared.EmailService;
import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.MailException;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;

/** Shared SMTP email sender implementation. */
@Service
public class EmailServiceImpl implements EmailService {

    private static final Logger log = LoggerFactory.getLogger(EmailServiceImpl.class);

    private final JavaMailSender mailSender;
    private final String fromAddress;
    private final String mailUsername;

    public EmailServiceImpl(
            JavaMailSender mailSender,
            @Value("${app.mail.from:no-reply@morningleafcafe.local}") String fromAddress,
            @Value("${spring.mail.username:}") String mailUsername) {
        this.mailSender = mailSender;
        this.fromAddress = fromAddress;
        this.mailUsername = mailUsername;
    }

    @Override
    public boolean sendVerificationEmail(String toEmail, String fullName, String verificationLink) {
        if (mailUsername == null || mailUsername.isBlank()) {
            log.warn("SMTP is not configured (MAIL_USERNAME is empty). Verification link for {}: {}",
                    toEmail, verificationLink);
            return false;
        }

        try {
            MimeMessage message = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, true, StandardCharsets.UTF_8.name());
            helper.setFrom(fromAddress);
            helper.setTo(toEmail);
            helper.setSubject("Verify your Morning Leaf Cafe account");
            helper.setText(buildVerificationHtml(fullName, verificationLink), true);
            mailSender.send(message);
            log.info("Verification email sent via SMTP to {}", toEmail);
            return true;
        } catch (MessagingException | MailException ex) {
            log.error("Failed to send verification email to {}: {}", toEmail, ex.getMessage());
            throw new BusinessException("Could not send verification email right now. Please try again later.");
        }
    }

    @Override
    @Async
    public void sendStaffBranchTransferEmail(String toEmail, String fullName, String closedBranchName, String reason,
                                             String targetBranchName, String targetAddress, String targetHours) {
        String subject = "[Morning Leaf Cafe] Thông báo điều chuyển chi nhánh làm việc";
        String body = """
                <p style="color:#4A5D52; font-size:15px; line-height:1.6;">
                  Xin chào <strong>%s</strong>,<br/>
                  Chi nhánh <strong>%s</strong> đã chính thức đóng cửa. Tài khoản nhân viên của bạn đã được Quản trị viên điều chuyển sang chi nhánh mới và vẫn tiếp tục hoạt động bình thường.
                </p>
                <div style="background:#F6F8F5; border-radius:12px; padding:16px 20px; margin:20px 0; border:1px solid #E2E8E0;">
                  <div style="font-size:13px; color:#6B7C72; margin-bottom:6px;">Lý do đóng chi nhánh cũ</div>
                  <div style="font-size:14px; color:#1B2A22; margin-bottom:14px;">%s</div>
                  <div style="font-size:13px; color:#6B7C72; margin-bottom:6px;">Chi nhánh làm việc mới</div>
                  <div style="font-size:15px; font-weight:700; color:#2F6B4F;">%s</div>
                  <div style="font-size:14px; color:#4A5D52; margin-top:4px;">Địa chỉ: %s</div>
                  <div style="font-size:14px; color:#4A5D52; margin-top:2px;">Giờ mở cửa: %s</div>
                </div>
                <p style="color:#4A5D52; font-size:14px; line-height:1.6;">
                  Vui lòng liên hệ Quản lý chi nhánh mới để nhận lịch làm việc. Cảm ơn bạn đã đồng hành cùng Morning Leaf Cafe!
                </p>
                """.formatted(
                safe(fullName, "Nhân viên"),
                safe(closedBranchName, "chi nhánh cũ"),
                safe(reason, "Không có ghi chú"),
                safe(targetBranchName, "Chi nhánh mới"),
                safe(targetAddress, "Đang cập nhật"),
                safe(targetHours, "Đang cập nhật"));

        sendBestEffort(toEmail, subject, wrapBrandCard("Thông báo điều chuyển chi nhánh", "#2F6B4F", "ĐIỀU CHUYỂN NHÂN SỰ", body),
                "branch-transfer (" + closedBranchName + " -> " + targetBranchName + ")");
    }

    @Override
    @Async
    public void sendStaffAccountLockedOnBranchCloseEmail(String toEmail, String fullName, String roleLabel,
                                                         String closedBranchName, String reason, int graceDays) {
        String subject = "[Morning Leaf Cafe] Thông báo đóng chi nhánh & tạm khóa tài khoản";
        String body = """
                <p style="color:#4A5D52; font-size:15px; line-height:1.6;">
                  Xin chào <strong>%s</strong> (%s),<br/>
                  Chi nhánh <strong>%s</strong> đã đóng cửa. Tài khoản làm việc của bạn tại chi nhánh này hiện đã được <strong>tạm khóa</strong>.
                </p>
                <div style="background:#FFF8F6; border-radius:12px; padding:16px 20px; margin:20px 0; border:1px solid #F2D6CE;">
                  <div style="font-size:13px; color:#8A4B3E; margin-bottom:6px;">Lý do đóng chi nhánh</div>
                  <div style="font-size:14px; color:#1B2A22; margin-bottom:14px;">%s</div>
                  <div style="font-size:13px; color:#8A4B3E; margin-bottom:6px;">Thời hạn ân hạn tài khoản</div>
                  <div style="font-size:14px; color:#1B2A22; line-height:1.5;">
                    Trong vòng <strong>%d ngày</strong> kể từ ngày đóng cửa, nếu Quản trị viên khôi phục chi nhánh, tài khoản của bạn sẽ được mở khóa lại. Sau thời hạn này, tài khoản sẽ được hệ thống tự động xóa hoặc gỡ khỏi chi nhánh.
                  </div>
                </div>
                <p style="color:#4A5D52; font-size:14px; line-height:1.6;">
                  Nếu bạn cần hỗ trợ hoặc có thắc mắc về bàn giao công việc, vui lòng liên hệ trực tiếp Quản trị viên hệ thống.
                </p>
                """.formatted(
                safe(fullName, "Bạn"),
                safe(roleLabel, "Nhân sự"),
                safe(closedBranchName, "chi nhánh"),
                safe(reason, "Không có ghi chú"),
                graceDays);

        sendBestEffort(toEmail, subject, wrapBrandCard("Tài khoản đã tạm khóa do đóng chi nhánh", "#B33A2E", "TẠM KHÓA TÀI KHOẢN", body),
                "branch-close-lock (" + closedBranchName + ", graceDays=" + graceDays + ")");
    }

    @Override
    @Async
    public void sendBranchRestoredAccountUnlockedEmail(String toEmail, String fullName, String roleLabel, String branchName) {
        String subject = "[Morning Leaf Cafe] Chi nhánh đã được khôi phục & mở khóa tài khoản";
        String body = """
                <p style="color:#4A5D52; font-size:15px; line-height:1.6;">
                  Xin chào <strong>%s</strong> (%s),<br/>
                  Chi nhánh <strong>%s</strong> đã được Quản trị viên khôi phục trong thời hạn ân hạn (hiện ở trạng thái <strong>Tạm ngưng</strong> để kiểm tra trước khi mở bán lại).
                </p>
                <div style="background:#F2F8F4; border-radius:12px; padding:16px 20px; margin:20px 0; border:1px solid #CFE3D6;">
                  <div style="font-size:14px; color:#1B2A22; line-height:1.5;">
                    Tài khoản của bạn đã được <strong>mở khóa</strong> và có thể đăng nhập trở lại hệ thống Morning Leaf Cafe.
                  </div>
                </div>
                <p style="color:#4A5D52; font-size:14px; line-height:1.6;">
                  Cảm ơn bạn đã tiếp tục đồng hành cùng Morning Leaf Cafe!
                </p>
                """.formatted(
                safe(fullName, "Bạn"),
                safe(roleLabel, "Nhân sự"),
                safe(branchName, "chi nhánh"));

        sendBestEffort(toEmail, subject, wrapBrandCard("Tài khoản đã được mở khóa trở lại", "#2F6B4F", "KHÔI PHỤC CHI NHÁNH", body),
                "branch-restore-unlock (" + branchName + ")");
    }

    @Override
    @Async
    public void sendOrderCancelledByBranchCloseEmail(String toEmail, String fullName, String orderCode, String branchName,
                                                     String reason, BigDecimal refundAmount, boolean hasCompensationVoucher) {
        String subject = "[Morning Leaf Cafe] Thông báo hủy đơn hàng " + (orderCode == null ? "" : orderCode) + " do đóng chi nhánh";
        boolean hasRefund = refundAmount != null && refundAmount.signum() > 0;
        String refundLine = hasRefund
                ? "Số tiền đã thanh toán <strong>" + escapeHtml(formatVnd(refundAmount))
                        + "</strong> đã được tạo yêu cầu hoàn tiền đầy đủ."
                : "Đơn hàng chưa phát sinh thanh toán nên bạn không bị trừ phí.";
        String voucherLine = hasCompensationVoucher
                ? "<div style=\"margin-top:8px;\">Hệ thống đã gửi tặng <strong>voucher xin lỗi</strong> vào mục Ví Voucher trong tài khoản của bạn.</div>"
                : "";

        String body = """
                <p style="color:#4A5D52; font-size:15px; line-height:1.6;">
                  Xin chào <strong>%s</strong>,<br/>
                  Morning Leaf Cafe chân thành xin lỗi vì đơn hàng <strong>%s</strong> tại chi nhánh <strong>%s</strong> buộc phải hủy do chi nhánh ngừng hoạt động.
                </p>
                <div style="background:#FFF8F6; border-radius:12px; padding:16px 20px; margin:20px 0; border:1px solid #F2D6CE;">
                  <div style="font-size:13px; color:#8A4B3E; margin-bottom:6px;">Lý do</div>
                  <div style="font-size:14px; color:#1B2A22; margin-bottom:14px;">%s</div>
                  <div style="font-size:13px; color:#8A4B3E; margin-bottom:6px;">Hoàn tiền &amp; đền bù</div>
                  <div style="font-size:14px; color:#1B2A22; line-height:1.5;">
                    %s
                    %s
                  </div>
                </div>
                <p style="color:#4A5D52; font-size:14px; line-height:1.6;">
                  Rất mong tiếp tục được phục vụ bạn tại các chi nhánh khác của Morning Leaf Cafe.
                </p>
                """.formatted(
                safe(fullName, "Quý khách"),
                safe(orderCode, ""),
                safe(branchName, "chi nhánh"),
                safe(reason, "Chi nhánh đóng cửa"),
                refundLine,
                voucherLine);

        sendBestEffort(toEmail, subject, wrapBrandCard("Đơn hàng đã bị hủy do đóng chi nhánh", "#B33A2E", "HỦY ĐƠN HÀNG", body),
                "branch-close-order-cancel (" + orderCode + ")");
    }

    @Override
    @Async
    public void sendRecurringOrderStoppedByBranchCloseEmail(String toEmail, String fullName, String branchName,
                                                            String reason, int stoppedPlanCount) {
        String subject = "[Morning Leaf Cafe] Gói đặt hàng định kỳ đã tạm dừng do chi nhánh đóng cửa";
        String body = """
                <p style="color:#4A5D52; font-size:15px; line-height:1.6;">
                  Xin chào <strong>%s</strong>,<br/>
                  Chi nhánh <strong>%s</strong> đã ngừng hoạt động. Vì vậy, <strong>%d gói đặt hàng định kỳ</strong> của bạn tại chi nhánh này đã được hệ thống tự động dừng để tránh phát sinh đơn mới.
                </p>
                <div style="background:#F6F8F5; border-radius:12px; padding:16px 20px; margin:20px 0; border:1px solid #E2E8E0;">
                  <div style="font-size:13px; color:#6B7C72; margin-bottom:6px;">Lý do đóng chi nhánh</div>
                  <div style="font-size:14px; color:#1B2A22;">%s</div>
                </div>
                <p style="color:#4A5D52; font-size:14px; line-height:1.6;">
                  Bạn có thể tạo lại gói đặt hàng định kỳ tại các chi nhánh đang mở cửa khác của Morning Leaf Cafe bất cứ lúc nào.
                </p>
                """.formatted(
                safe(fullName, "Quý khách"),
                safe(branchName, "chi nhánh"),
                Math.max(stoppedPlanCount, 1),
                safe(reason, "Chi nhánh đóng cửa"));

        sendBestEffort(toEmail, subject, wrapBrandCard("Gói đặt định kỳ đã tự động dừng", "#2F6B4F", "ĐƠN ĐỊNH KỲ", body),
                "branch-close-recurring-stop (" + branchName + ", plans=" + stoppedPlanCount + ")");
    }

    /** Best-effort SMTP delivery: never throws out to callers or rolls back business transactions. */
    private void sendBestEffort(String toEmail, String subject, String htmlBody, String context) {
        if (toEmail == null || toEmail.isBlank()) {
            log.warn("[email] Skipped {} because recipient email is blank", context);
            return;
        }
        if (mailUsername == null || mailUsername.isBlank()) {
            log.info("[email][SMTP not configured] Would send '{}' to {} ({})", subject, toEmail, context);
            return;
        }
        try {
            MimeMessage message = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, true, StandardCharsets.UTF_8.name());
            helper.setFrom(fromAddress);
            helper.setTo(toEmail.trim());
            helper.setSubject(subject);
            helper.setText(htmlBody, true);
            mailSender.send(message);
            log.info("[email] Sent '{}' to {} ({})", subject, toEmail, context);
        } catch (MessagingException | RuntimeException ex) {
            log.error("[email] Failed to send '{}' to {} ({}): {}", subject, toEmail, context, ex.getMessage());
        }
    }

    private String wrapBrandCard(String heading, String badgeColor, String badgeText, String innerBodyHtml) {
        return """
                <div style="font-family: 'Segoe UI', Arial, sans-serif; background:#F6F8F5; padding:32px 16px;">
                  <div style="max-width:560px; margin:0 auto; background:#FFFFFF; border-radius:20px; padding:32px; border:1px solid #E2E8E0;">
                    <div style="display:flex; justify-content:space-between; align-items:center; margin-bottom:12px;">
                      <span style="font-size:13px; font-weight:700; letter-spacing:0.08em; color:#2F6B4F; text-transform:uppercase;">
                        Morning Leaf Cafe
                      </span>
                      <span style="display:inline-block; background:%s; color:#FFFFFF; font-size:11px; font-weight:700; padding:4px 10px; border-radius:9999px; letter-spacing:0.04em;">
                        %s
                      </span>
                    </div>
                    <h2 style="margin:8px 0 14px; color:#1B2A22; font-size:21px; line-height:1.35;">%s</h2>
                    %s
                    <hr style="border:none; border-top:1px solid #E2E8E0; margin:24px 0;"/>
                    <p style="color:#8A9A90; font-size:12px; margin:0; line-height:1.5;">
                      Đây là email thông báo tự động từ hệ thống Morning Leaf Cafe. Vui lòng không trả lời trực tiếp email này.
                    </p>
                  </div>
                </div>
                """.formatted(badgeColor, escapeHtml(badgeText), escapeHtml(heading), innerBodyHtml);
    }

    private String buildVerificationHtml(String fullName, String verificationLink) {
        String safeName = escapeHtml(fullName == null ? "Guest" : fullName);
        String safeLink = escapeHtml(verificationLink);
        return """
                <div style="font-family: 'Segoe UI', Arial, sans-serif; background:#F6F8F5; padding:32px 16px;">
                  <div style="max-width:520px; margin:0 auto; background:#FFFFFF; border-radius:20px; padding:32px; border:1px solid #E2E8E0;">
                    <div style="font-size:14px; font-weight:700; letter-spacing:0.08em; color:#2F6B4F; text-transform:uppercase;">
                      Morning Leaf Cafe
                    </div>
                    <h2 style="margin:12px 0 8px; color:#1B2A22; font-size:22px;">Verify your email address</h2>
                    <p style="color:#4A5D52; font-size:15px; line-height:1.6;">
                      Hello %s,<br/>
                      Thank you for creating an account at Morning Leaf Cafe. Click the button below to activate your account and start ordering.
                    </p>
                    <div style="margin:28px 0; text-align:center;">
                      <a href="%s" style="display:inline-block; background:#2F6B4F; color:#FFFFFF; text-decoration:none; padding:12px 28px; border-radius:9999px; font-weight:600; font-size:15px;">
                        Verify Email Address
                      </a>
                    </div>
                    <p style="color:#6B7C72; font-size:13px; line-height:1.5;">
                      This verification link will expire in 24 hours. If the button does not work, copy and paste this link into your browser:<br/>
                      <a href="%s" style="color:#2F6B4F; word-break:break-all;">%s</a>
                    </p>
                    <hr style="border:none; border-top:1px solid #E2E8E0; margin:24px 0;"/>
                    <p style="color:#8A9A90; font-size:12px; margin:0;">
                      If you did not create this account, you can safely ignore this email.
                    </p>
                  </div>
                </div>
                """.formatted(safeName, safeLink, safeLink, safeLink);
    }

    private String safe(String value, String fallback) {
        return escapeHtml(value == null || value.isBlank() ? fallback : value.trim());
    }

    private String formatVnd(BigDecimal amount) {
        DecimalFormatSymbols symbols = new DecimalFormatSymbols();
        symbols.setGroupingSeparator('.');
        return new DecimalFormat("#,##0", symbols).format(amount) + " ₫";
    }

    private String escapeHtml(String input) {
        return input
                .replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;")
                .replace("\"", "&quot;")
                .replace("'", "&#39;");
    }
}
