package com.clinicq.appointment.common.email;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.MediaType;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.net.http.HttpClient;
import java.time.Duration;
import java.util.List;

@Slf4j
@Component
@ConditionalOnProperty(name = "clinicq.email.provider", havingValue = "brevo")
public class BrevoEmailSender implements EmailSender {

    private static final String BASE_URL = "https://api.brevo.com/v3";

    private final RestClient restClient;
    private final Sender sender;

    public BrevoEmailSender(@Value("${clinicq.email.brevo.api-key}") String apiKey,
                            @Value("${clinicq.email.brevo.sender-email}") String senderEmail,
                            @Value("${clinicq.email.brevo.sender-name}") String senderName) {
        // Fail at startup, not on the first invitation
        if (apiKey.isBlank() || senderEmail.isBlank()) {
            throw new IllegalStateException(
                    "clinicq.email.provider=brevo needs BREVO_API_KEY and BREVO_SENDER_EMAIL to be set");
        }

        HttpClient httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(5))
                .build();
        JdkClientHttpRequestFactory requestFactory = new JdkClientHttpRequestFactory(httpClient);
        requestFactory.setReadTimeout(Duration.ofSeconds(10));   // never hang a request thread on a slow provider

        this.restClient = RestClient.builder()
                .baseUrl(BASE_URL)
                .requestFactory(requestFactory)
                .defaultHeader("api-key", apiKey)
                .build();
        this.sender = new Sender(senderName, senderEmail);
    }

    @Override
    public void send(EmailMessage message) {
        BrevoRequest body = new BrevoRequest(
                sender,
                List.of(new Recipient(message.to())),
                message.subject(),
                message.body());

        restClient.post()
                .uri("/smtp/email")
                .contentType(MediaType.APPLICATION_JSON)
                .body(body)
                .retrieve()
                .toBodilessEntity();          // 4xx/5xx → RestClientResponseException

        log.info("Email sent via Brevo to {} ({})", message.to(), message.subject());
    }

    // Brevo's JSON shape: {"sender":{...},"to":[{"email":...}],"subject":...,"textContent":...}
    private record Sender(String name, String email) { }
    private record Recipient(String email) { }
    private record BrevoRequest(Sender sender, List<Recipient> to, String subject, String textContent) { }

}
