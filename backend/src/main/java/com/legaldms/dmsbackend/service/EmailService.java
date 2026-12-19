package com.legaldms.dmsbackend.service;

import com.legaldms.dmsbackend.domain.User;
import jakarta.mail.internet.MimeMessage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;

/**
 * Sends transactional account emails (invite / set password and password
 * reset). In log-only mode (dev and tests) the link is logged instead of being
 * sent over SMTP. Message bodies never include the link in application logs
 * when SMTP delivery is attempted.
 */
@Service
public class EmailService {

    private static final Logger log = LoggerFactory.getLogger(EmailService.class);

    private final ObjectProvider<JavaMailSender> mailSenderProvider;
    private final EmailTemplateRenderer templateRenderer;
    private final boolean logOnly;
    private final String fromAddress;

    public EmailService(ObjectProvider<JavaMailSender> mailSenderProvider,
                        EmailTemplateRenderer templateRenderer,
                        @Value("${app.mail.log-only:true}") boolean logOnly,
                        @Value("${app.mail.from:}") String fromAddress,
                        @Value("${spring.mail.username:}") String mailUsername) {
        this.mailSenderProvider = mailSenderProvider;
        this.templateRenderer = templateRenderer;
        this.logOnly = logOnly;
        this.fromAddress = firstNonBlank(fromAddress, mailUsername);
    }

    public DeliveryOutcome sendInvite(User user, String link) {
        return deliver("invite", user, link, templateRenderer.invite(user.getFullName(), link));
    }

    public DeliveryOutcome sendPasswordReset(User user, String link) {
        return deliver("password-reset", user, link, templateRenderer.passwordReset(user.getFullName(), link));
    }

    private DeliveryOutcome deliver(String templateName, User user, String link,
                                    EmailTemplateRenderer.RenderedEmail email) {
        if (logOnly) {
            log.info("Email log-only mode: template={} link={}", templateName, link);
            return DeliveryOutcome.LOGGED;
        }

        JavaMailSender mailSender = mailSenderProvider.getIfAvailable();
        if (mailSender == null || isBlank(fromAddress) || user.getEmail() == null || user.getEmail().isBlank()) {
            log.warn("Email delivery unavailable: template={} reason={}", templateName,
                    mailSender == null ? "mail-sender-not-configured" : "incomplete-mail-configuration");
            return DeliveryOutcome.FAILED;
        }

        try {
            MimeMessage message = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, true, StandardCharsets.UTF_8.name());
            helper.setFrom(fromAddress);
            helper.setTo(user.getEmail());
            helper.setSubject(email.subject());
            helper.setText(email.text(), email.html());
            message.saveChanges();
            mailSender.send(message);
            return DeliveryOutcome.SENT;
        } catch (Exception ex) {
            // Never log recipient addresses, message bodies or tokens.
            log.warn("Email delivery failed: template={} error={}", templateName, ex.getClass().getSimpleName());
            return DeliveryOutcome.FAILED;
        }
    }

    private static String firstNonBlank(String first, String second) {
        if (!isBlank(first)) {
            return first.trim();
        }
        if (!isBlank(second)) {
            return second.trim();
        }
        return null;
    }

    private static boolean isBlank(String value) {
        return value == null || value.isBlank();
    }

    public enum DeliveryOutcome {
        SENT("email"),
        LOGGED("console"),
        FAILED("failed");

        private final String auditValue;

        DeliveryOutcome(String auditValue) {
            this.auditValue = auditValue;
        }

        public String getAuditValue() {
            return auditValue;
        }
    }
}
