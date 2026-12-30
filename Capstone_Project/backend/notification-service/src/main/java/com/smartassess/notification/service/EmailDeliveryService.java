package com.smartassess.notification.service;

import com.smartassess.notification.domain.EmailDeliveryLog;
import com.smartassess.notification.domain.EmailStatus;
import com.smartassess.notification.repository.EmailDeliveryLogRepository;
import jakarta.mail.internet.MimeMessage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.UUID;

@Service
public class EmailDeliveryService {
    private static final Logger log = LoggerFactory.getLogger(EmailDeliveryService.class);

    private final ObjectProvider<JavaMailSender> mailSenderProvider;
    private final EmailDeliveryLogRepository emailLogs;
    private final boolean mailEnabled;
    private final String fromAddress;
    private final String smtpHost;

    public EmailDeliveryService(ObjectProvider<JavaMailSender> mailSenderProvider,
                                EmailDeliveryLogRepository emailLogs,
                                @Value("${app.mail.enabled:false}") boolean mailEnabled,
                                @Value("${app.mail.from:noreply@smartassess.local}") String fromAddress,
                                @Value("${spring.mail.host:}") String smtpHost) {
        this.mailSenderProvider = mailSenderProvider;
        this.emailLogs = emailLogs;
        this.mailEnabled = mailEnabled;
        this.fromAddress = fromAddress;
        this.smtpHost = smtpHost == null ? "" : smtpHost;
    }

    @Transactional
    public EmailDeliveryLog sendEmailSync(UUID notificationId, String to, String subject, String messageBody) {
        EmailDeliveryLog entry = new EmailDeliveryLog();
        entry.setNotificationId(notificationId);
        entry.setRecipientEmail(to);
        entry.setSubject(subject);
        entry.setAttemptCount(1);

        JavaMailSender mailSender = mailSenderProvider.getIfAvailable();
        if (!mailEnabled || smtpHost.isBlank() || mailSender == null) {
            entry.setStatus(EmailStatus.SKIPPED);
            entry.setErrorMessage("SMTP delivery disabled or not configured (MAIL_ENABLED=false or SMTP_HOST blank)");
            log.info("Email skipped (SMTP disabled) to={} subject={}", to, subject);
            return emailLogs.save(entry);
        }

        try {
            MimeMessage mimeMessage = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(mimeMessage, true, StandardCharsets.UTF_8.name());
            helper.setFrom(fromAddress);
            helper.setTo(to);
            helper.setSubject("[SmartAssess] " + subject);
            helper.setText(messageBody, buildHtmlBody(subject, messageBody));
            mailSender.send(mimeMessage);
            entry.setStatus(EmailStatus.SENT);
            entry.setSentAt(Instant.now());
            log.info("Email sent successfully to={} subject={}", to, subject);
        } catch (Exception exception) {
            entry.setStatus(EmailStatus.FAILED);
            entry.setErrorMessage(truncate(exception.getMessage(), 950));
            log.warn("Email delivery failed to={} subject={} reason={}", to, subject, exception.getMessage());
        }
        return emailLogs.save(entry);
    }

    @Async
    public void sendEmailAsync(UUID notificationId, String to, String subject, String messageBody) {
        sendEmailSync(notificationId, to, subject, messageBody);
    }

    private String buildHtmlBody(String title, String body) {
        String safeTitle = escapeHtml(title);
        String safeBody = escapeHtml(body).replace("\n", "<br/>");
        return """
                <div style="font-family:Inter,Arial,sans-serif;max-width:600px;margin:0 auto;padding:24px;background:#f8fafc;border-radius:12px;">
                  <div style="background:linear-gradient(135deg,#2563eb,#4f46e5);color:#ffffff;padding:20px 24px;border-radius:10px 10px 0 0;">
                    <h2 style="margin:0;font-size:20px;">SmartAssess</h2>
                  </div>
                  <div style="background:#ffffff;padding:24px;border:1px solid #e2e8f0;border-top:none;border-radius:0 0 10px 10px;">
                    <h3 style="margin-top:0;color:#0f172a;">%s</h3>
                    <p style="color:#334155;line-height:1.6;">%s</p>
                    <hr style="border:none;border-top:1px solid #e2e8f0;margin:24px 0;"/>
                    <p style="font-size:12px;color:#64748b;margin:0;">This is an automated notification from SmartAssess. You can manage your notification preferences in your dashboard.</p>
                  </div>
                </div>
                """.formatted(safeTitle, safeBody);
    }

    private String escapeHtml(String value) {
        if (value == null) return "";
        return value.replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;")
                .replace("\"", "&quot;");
    }

    private String truncate(String value, int maxLen) {
        if (value == null) return null;
        return value.length() <= maxLen ? value : value.substring(0, maxLen);
    }
}
