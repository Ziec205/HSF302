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
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;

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
            helper.setSubject("Xác minh tài khoản Morning Leaf Cafe");
            helper.setText(buildVerificationHtml(fullName, verificationLink), true);
            mailSender.send(message);
            log.info("Verification email sent via SMTP to {}", toEmail);
            return true;
        } catch (MessagingException | MailException ex) {
            log.error("Failed to send verification email to {}: {}", toEmail, ex.getMessage());
            throw new BusinessException("Chưa gửi được email xác minh. Vui lòng thử lại sau.");
        }
    }

    private String buildVerificationHtml(String fullName, String verificationLink) {
        String safeName = escapeHtml(fullName == null ? "bạn" : fullName);
        String safeLink = escapeHtml(verificationLink);
        return """
                <div style="font-family: 'Segoe UI', Arial, sans-serif; background:#F6F8F5; padding:32px 16px;">
                  <div style="max-width:520px; margin:0 auto; background:#FFFFFF; border-radius:20px; padding:32px; border:1px solid #E2E8E0;">
                    <div style="font-size:14px; font-weight:700; letter-spacing:0.08em; color:#2F6B4F; text-transform:uppercase;">
                      Morning Leaf Cafe
                    </div>
                    <h2 style="margin:12px 0 8px; color:#1B2A22; font-size:22px;">Xác minh địa chỉ email của bạn</h2>
                    <p style="color:#4A5D52; font-size:15px; line-height:1.6;">
                      Xin chào %s,<br/>
                      Cảm ơn bạn đã tạo tài khoản tại Morning Leaf Cafe. Nhấn nút bên dưới để kích hoạt tài khoản và bắt đầu đặt món.
                    </p>
                    <div style="margin:28px 0; text-align:center;">
                      <a href="%s" style="display:inline-block; background:#2F6B4F; color:#FFFFFF; text-decoration:none; padding:12px 28px; border-radius:9999px; font-weight:600; font-size:15px;">
                        Xác minh email
                      </a>
                    </div>
                    <p style="color:#6B7C72; font-size:13px; line-height:1.5;">
                      Liên kết này hết hạn sau 24 giờ. Nếu nút không hoạt động, hãy sao chép liên kết sau và dán vào trình duyệt:<br/>
                      <a href="%s" style="color:#2F6B4F; word-break:break-all;">%s</a>
                    </p>
                    <hr style="border:none; border-top:1px solid #E2E8E0; margin:24px 0;"/>
                    <p style="color:#8A9A90; font-size:12px; margin:0;">
                      Nếu bạn không tạo tài khoản này, hãy bỏ qua email này.
                    </p>
                  </div>
                </div>
                """.formatted(safeName, safeLink, safeLink, safeLink);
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
