package com.clinicq.appointment.common.email;

import org.springframework.web.util.HtmlUtils;

import java.util.List;
import java.util.stream.Collectors;

/**
 * The HTML layout for every ClinicQ email: a card with a heading, paragraphs and one button.
 * Tables and inline styles only, because email apps (Gmail, Outlook) strip most CSS.
 * Every argument is plain text and is HTML-escaped here.
 */
public final class EmailLayout {

    private EmailLayout() {
    }

    public static String withButton(String heading, List<String> paragraphs, String buttonText, String buttonUrl, String footnote) {
        String body = paragraphs.stream().map(p -> "<p style=\"margin:0 0 16px;font-size:15px;line-height:22px;color:#334155\">" + esc(p) + "</p>").collect(Collectors.joining("\n"));

        return """
                <!DOCTYPE html>
                <html>
                <body style="margin:0;padding:0;background:#f1f5f9;font-family:Arial,Helvetica,sans-serif">
                <table role="presentation" width="100%%" cellpadding="0" cellspacing="0" style="background:#f1f5f9;padding:32px 16px">
                  <tr><td align="center">
                    <table role="presentation" width="100%%" cellpadding="0" cellspacing="0" style="max-width:520px;background:#ffffff;border-radius:8px">
                      <tr><td style="padding:20px 32px;border-bottom:1px solid #e2e8f0;font-size:20px;font-weight:bold;color:#0f766e">ClinicQ</td></tr>
                      <tr><td style="padding:32px">
                        <h1 style="margin:0 0 16px;font-size:20px;line-height:28px;color:#0f172a">%s</h1>
                        %s
                        <table role="presentation" cellpadding="0" cellspacing="0" style="margin:8px 0 24px">
                          <tr><td style="background:#0f766e;border-radius:6px">
                            <a href="%s" style="display:inline-block;padding:12px 24px;font-size:15px;font-weight:bold;color:#ffffff;text-decoration:none">%s</a>
                          </td></tr>
                        </table>
                        <p style="margin:0 0 4px;font-size:13px;color:#64748b">If the button doesn't work, copy this link into your browser:</p>
                        <p style="margin:0 0 24px;font-size:13px;word-break:break-all"><a href="%s" style="color:#0f766e">%s</a></p>
                        <p style="margin:0;font-size:13px;line-height:20px;color:#64748b">%s</p>
                      </td></tr>
                    </table>
                    <p style="margin:16px 0 0;font-size:12px;color:#94a3b8">Sent by ClinicQ · Appointment and queue management for clinics</p>
                  </td></tr>
                </table>
                </body>
                </html>
                """.formatted(esc(heading), body, esc(buttonUrl), esc(buttonText), esc(buttonUrl), esc(buttonUrl), esc(footnote));
    }

    private static String esc(String text) {
        return HtmlUtils.htmlEscape(text);
    }
}