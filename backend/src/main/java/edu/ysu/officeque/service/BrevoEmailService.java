
package edu.ysu.officeque.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.io.IOException;

@Service
public class BrevoEmailService {

    private final String apiKey;
    private final String senderEmail;
    private final ObjectMapper mapper;

    private final HttpClient client = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(5))
            .build();

    public BrevoEmailService(
            @Value("${BREVO_API_KEY:}") String apiKey,
            @Value("${OFFICEQUE_OTP_SENDER:}")
            String senderEmail,
            ObjectMapper mapper) {
        this.apiKey = apiKey;
        this.senderEmail = senderEmail;
        this.mapper = mapper;
    }

    public void sendVerificationCode(String email, String code) {

        if (apiKey.isBlank()) {
            throw new IllegalStateException(
                    "Email verification is not configured.");
        }

        try {
            String body = mapper.writeValueAsString(Map.of(
                    "sender", Map.of(
                            "name", "OfficeQue",
                            "email", senderEmail
                    ),
                    "to", List.of(Map.of("email", email)),
                    "subject", "OfficeQue - Verify your email",
                    "textContent",
                    "Your OfficeQue verification code is: " + code
                    + "\n\nThis code expires in 5 minutes."
                    + "\nDo not share this code with anyone."
                    + "\n\nIf you did not request this code, ignore this email."
                    + "\n\nOfficeQue - Academic Software Engineering Project."
            ));

            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(
                            "https://api.brevo.com/v3/smtp/email"))
                    .timeout(Duration.ofSeconds(10))
                    .header("api-key", apiKey)
                    .header("accept", "application/json")
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(body))
                    .build();

            HttpResponse<Void> response = client.send(
                    request, HttpResponse.BodyHandlers.discarding());

            if (response.statusCode() < 200
                    || response.statusCode() >= 300) {
                throw new IllegalStateException(
                        "Unable to send verification email. Try again later.");
            }

        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException(
                    "Email verification was interrupted.");

        } catch (IOException ex) {
            throw new IllegalStateException(
                    "Unable to send verification email. Try again later.");
        }
    }
}
