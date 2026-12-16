package com.clinicq.appointment.common.email;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class EmailLayoutTest {

    @Test
    void putsTheContentAndButtonIntoTheLayout() {
        String html = EmailLayout.withButton("You're invited", List.of("Hi Zoya,", "Welcome."),
                "Set your password", "https://app.test/accept-invite?token=abc", "Works for 72 hours.");

        assertThat(html)
                .startsWith("<!DOCTYPE html>")
                .contains("You&#39;re invited")                                  // the apostrophe is escaped too
                .contains("<p style=").contains("Hi Zoya,").contains("Welcome.")
                .contains("href=\"https://app.test/accept-invite?token=abc\"")
                .contains(">Set your password</a>")
                .contains("Works for 72 hours.");
    }

    @Test
    void escapesUserTypedText_soItCannotInjectHtml() {
        String html = EmailLayout.withButton(
                "Join <b>Evil</b> Clinic",
                List.of("<a href=\"https://evil.test\">Verify your account</a>"),
                "Go", "https://app.test/x", "note");

        assertThat(html)
                .doesNotContain("<b>Evil</b>")
                .doesNotContain("href=\"https://evil.test\"")
                .contains("Join &lt;b&gt;Evil&lt;/b&gt; Clinic");
    }

    @Test
    void escapesAmpersandsInTheLink() {
        String html = EmailLayout.withButton("Hi", List.of(), "Go", "https://app.test/?a=1&b=2", "note");

        assertThat(html).contains("href=\"https://app.test/?a=1&amp;b=2\"");    // valid HTML; the browser reads it as &
    }
}