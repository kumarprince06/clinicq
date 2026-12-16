package com.clinicq.appointment.common.email;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Test-only EmailSender: keeps every email instead of sending it, so tests can read the links. */
public class CapturingEmailSender implements EmailSender {

    // Everything after "token=" up to a space, quote or "<": the whole token, whatever its characters
    private static final Pattern TOKEN = Pattern.compile("token=([^\\s\"<]+)");

    private final List<EmailMessage> sent = new CopyOnWriteArrayList<>();

    @Override
    public void send(EmailMessage message) {
        sent.add(message);
    }

    /** All emails sent since the last clear(), oldest first. */
    public List<EmailMessage> sent() {
        return List.copyOf(sent);
    }

    public EmailMessage last() {
        if (sent.isEmpty()) {
            throw new AssertionError("No email was sent");
        }
        return sent.get(sent.size() - 1);
    }

    /** The invitation token from the link in the last email's plain-text version. */
    public String lastToken() {
        Matcher matcher = TOKEN.matcher(last().body());
        if (!matcher.find()) {
            throw new AssertionError("The last email has no invitation link:\n" + last().body());
        }
        return matcher.group(1);
    }

    public void clear() {
        sent.clear();
    }
}