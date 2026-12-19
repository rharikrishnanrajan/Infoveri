package com.legaldms.dmsbackend.service;

import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.Map;

/**
 * Loads the plain-text and HTML email templates from the classpath and fills
 * their placeholders. HTML values are escaped before substitution.
 */
@Component
public class EmailTemplateRenderer {

    private static final String BASE_PATH = "templates/email/";
    private static final int RESET_LINK_TTL_MINUTES = 30;

    private final String inviteText;
    private final String inviteHtml;
    private final String passwordResetText;
    private final String passwordResetHtml;

    public EmailTemplateRenderer() {
        this.inviteText = load("invite.txt");
        this.inviteHtml = load("invite.html");
        this.passwordResetText = load("password-reset.txt");
        this.passwordResetHtml = load("password-reset.html");
    }

    public RenderedEmail invite(String fullName, String link) {
        String name = displayName(fullName);
        return new RenderedEmail(
                "You have been invited to Infoveri",
                renderPlain(inviteText, name, link),
                renderHtml(inviteHtml, name, link)
        );
    }

    public RenderedEmail passwordReset(String fullName, String link) {
        String name = displayName(fullName);
        return new RenderedEmail(
                "Reset your Infoveri password",
                renderPlain(passwordResetText, name, link),
                renderHtml(passwordResetHtml, name, link)
        );
    }

    private String renderPlain(String template, String fullName, String link) {
        return template
                .replace("{{fullName}}", fullName)
                .replace("{{link}}", link)
                .replace("{{expiresMinutes}}", String.valueOf(RESET_LINK_TTL_MINUTES));
    }

    private String renderHtml(String template, String fullName, String link) {
        return template
                .replace("{{fullName}}", escapeHtml(fullName))
                .replace("{{link}}", escapeHtml(link))
                .replace("{{expiresMinutes}}", String.valueOf(RESET_LINK_TTL_MINUTES));
    }

    private String displayName(String fullName) {
        if (fullName == null || fullName.isBlank()) {
            return "there";
        }
        return fullName.trim();
    }

    static String escapeHtml(String value) {
        if (value == null) {
            return "";
        }
        return value
                .replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;")
                .replace("\"", "&quot;")
                .replace("'", "&#39;");
    }

    private static String load(String fileName) {
        ClassPathResource resource = new ClassPathResource(BASE_PATH + fileName);
        try (InputStream in = resource.getInputStream()) {
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        } catch (IOException ex) {
            throw new IllegalStateException("Missing email template: " + BASE_PATH + fileName, ex);
        }
    }

    public record RenderedEmail(String subject, String text, String html) {
    }
}
