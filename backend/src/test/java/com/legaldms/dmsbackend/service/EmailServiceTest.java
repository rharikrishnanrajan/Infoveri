package com.legaldms.dmsbackend.service;

import com.legaldms.dmsbackend.domain.User;
import jakarta.mail.Multipart;
import jakarta.mail.Part;
import jakarta.mail.Session;
import jakarta.mail.internet.MimeMessage;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.mail.javamail.JavaMailSender;

import java.util.Properties;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class EmailServiceTest {

    private JavaMailSender mailSender;
    private ObjectProvider<JavaMailSender> mailSenderProvider;
    private EmailTemplateRenderer renderer;

    @BeforeEach
    @SuppressWarnings("unchecked")
    void setUp() {
        mailSender = mock(JavaMailSender.class);
        mailSenderProvider = mock(ObjectProvider.class);
        renderer = new EmailTemplateRenderer();
    }

    @Test
    void logOnlyModeLogsInsteadOfSending() {
        EmailService service = new EmailService(mailSenderProvider, renderer, true, "noreply@example.test", "");

        EmailService.DeliveryOutcome outcome = service.sendInvite(user(), "https://dms.example.test/reset?token=abc");

        assertThat(outcome).isEqualTo(EmailService.DeliveryOutcome.LOGGED);
        verifyNoInteractions(mailSender, mailSenderProvider);
    }

    @Test
    void sendsMultipartTextAndHtmlEmailAndFallsBackToSmtpUsernameAsFrom() throws Exception {
        when(mailSenderProvider.getIfAvailable()).thenReturn(mailSender);
        when(mailSender.createMimeMessage()).thenReturn(new MimeMessage(Session.getInstance(new Properties())));
        EmailService service = new EmailService(mailSenderProvider, renderer, false, "", "smtp-user@example.test");

        EmailService.DeliveryOutcome outcome = service.sendPasswordReset(
                user(), "https://dms.example.test/reset?token=secret-token");

        assertThat(outcome).isEqualTo(EmailService.DeliveryOutcome.SENT);
        ArgumentCaptor<MimeMessage> captor = ArgumentCaptor.forClass(MimeMessage.class);
        verify(mailSender).send(captor.capture());
        MimeMessage sent = captor.getValue();
        assertThat(sent.getSubject()).containsIgnoringCase("reset");
        assertThat(sent.getFrom()[0].toString()).contains("smtp-user@example.test");
        assertThat(sent.getAllRecipients()[0].toString()).isEqualTo("user@example.test");
        assertThat(sent.getContentType()).startsWith("multipart/");
        String body = collectText(sent);
        assertThat(body)
                .contains("Hello Test User")
                .contains("https://dms.example.test/reset?token=secret-token")
                .contains("<html");
    }

    @Test
    void returnsFailedWhenMailSenderOrAddressIsMissing() {
        when(mailSenderProvider.getIfAvailable()).thenReturn(null);
        EmailService noSender = new EmailService(mailSenderProvider, renderer, false, "noreply@example.test", "");
        assertThat(noSender.sendInvite(user(), "https://dms.example.test/reset?token=abc"))
                .isEqualTo(EmailService.DeliveryOutcome.FAILED);

        EmailService noAddress = new EmailService(mailSenderProvider, renderer, false, "", "");
        assertThat(noAddress.sendInvite(user(), "https://dms.example.test/reset?token=abc"))
                .isEqualTo(EmailService.DeliveryOutcome.FAILED);
        verify(mailSender, never()).send(any(MimeMessage.class));
    }

    @Test
    void returnsFailedAndSwallowsSmtpErrors() {
        when(mailSenderProvider.getIfAvailable()).thenReturn(mailSender);
        when(mailSender.createMimeMessage()).thenReturn(new MimeMessage(Session.getInstance(new Properties())));
        doThrow(new RuntimeException("smtp unavailable"))
                .when(mailSender).send(any(MimeMessage.class));
        EmailService service = new EmailService(mailSenderProvider, renderer, false, "noreply@example.test", "");

        EmailService.DeliveryOutcome outcome = service.sendInvite(user(), "https://dms.example.test/reset?token=abc");

        assertThat(outcome).isEqualTo(EmailService.DeliveryOutcome.FAILED);
    }

    private static String collectText(Part part) throws Exception {
        if (part.isMimeType("text/*")) {
            return String.valueOf(part.getContent());
        }
        if (part.isMimeType("multipart/*")) {
            Multipart multipart = (Multipart) part.getContent();
            StringBuilder text = new StringBuilder();
            for (int i = 0; i < multipart.getCount(); i++) {
                text.append(collectText(multipart.getBodyPart(i))).append('\n');
            }
            return text.toString();
        }
        return "";
    }

    private static User user() {
        User user = new User();
        user.setEmail("user@example.test");
        user.setFullName("Test User");
        return user;
    }
}
