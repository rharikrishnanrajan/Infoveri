package com.legaldms.dmsbackend.service;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class EmailTemplateRendererTest {

    private final EmailTemplateRenderer renderer = new EmailTemplateRenderer();

    @Test
    void rendersInvitePlainTextAndHtmlWithLinkAndExpiry() {
        EmailTemplateRenderer.RenderedEmail email =
                renderer.invite("Alice Advocate", "https://dms.example.test/reset-password?token=abc");

        assertThat(email.subject()).contains("invited");
        assertThat(email.text())
                .contains("Hello Alice Advocate")
                .contains("https://dms.example.test/reset-password?token=abc")
                .contains("30 minutes")
                .doesNotContain("<html");
        assertThat(email.html())
                .contains("Hello Alice Advocate")
                .contains("href=\"https://dms.example.test/reset-password?token=abc\"")
                .contains("30 minutes");
    }

    @Test
    void rendersPasswordResetPlainTextAndHtml() {
        EmailTemplateRenderer.RenderedEmail email =
                renderer.passwordReset("Bob Clerk", "https://dms.example.test/reset-password?token=xyz");

        assertThat(email.subject()).containsIgnoringCase("reset");
        assertThat(email.text()).contains("password reset was requested").contains("token=xyz");
        assertThat(email.html()).contains("<html").contains("token=xyz");
    }

    @Test
    void escapesHtmlInHtmlPartOnlyAndHandlesMissingName() {
        EmailTemplateRenderer.RenderedEmail email =
                renderer.invite("<script>alert('x')</script> & Co", "https://dms.example.test/reset?token=a&b=1");

        assertThat(email.html())
                .doesNotContain("<script>")
                .contains("&lt;script&gt;alert(&#39;x&#39;)&lt;/script&gt; &amp; Co")
                .contains("token=a&amp;b=1");
        assertThat(email.text()).contains("<script>alert('x')</script> & Co").contains("token=a&b=1");

        EmailTemplateRenderer.RenderedEmail unnamed =
                renderer.passwordReset(null, "https://dms.example.test/reset?token=abc");
        assertThat(unnamed.text()).contains("Hello there");
    }
}
