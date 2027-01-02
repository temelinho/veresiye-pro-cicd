package com.veresiyepro.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.veresiyepro.model.MailMessage;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Brevo üzerinden gerçek mail gönderir: https://developers.brevo.com/reference/sendtransacemail */
public class BrevoMailSender implements MailSender {

    public static final URI DEFAULT_URL = URI.create("https://api.brevo.com/v3/smtp/email");

    private static final ObjectMapper JSON = new ObjectMapper();
    private static final int CREATED = 201;

    private final HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build();
    private final URI url;
    private final String apiKey;
    private final String from;

    /** @param from Brevo'da doğrulanmış gönderen adresi */
    public BrevoMailSender(URI url, String apiKey, String from) {
        this.url = url;
        this.apiKey = apiKey;
        this.from = from;
    }

    @Override
    public void send(MailMessage message) {
        HttpResponse<String> response;
        try {
            HttpRequest request = HttpRequest.newBuilder(url)
                    .timeout(Duration.ofSeconds(15))
                    .header("api-key", apiKey)
                    .header("Content-Type", "application/json")
                    .header("Accept", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(toJson(message)))
                    .build();
            response = http.send(request, HttpResponse.BodyHandlers.ofString());
        } catch (IOException e) {
            throw new MailException("Mail servisine ulaşılamadı", e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new MailException("Mail gönderimi yarıda kesildi", e);
        }
        if (response.statusCode() != CREATED) {
            throw new MailException("Mail servisi isteği reddetti: HTTP " + response.statusCode()
                    + " " + errorCode(response.body()), null);
        }
    }

    @Override
    public boolean isSimulated() {
        return false;
    }

    private String toJson(MailMessage message) throws JsonProcessingException {
        Map<String, Object> mail = new LinkedHashMap<>();
        mail.put("sender", Map.of("name", message.senderName(), "email", from));
        mail.put("to", List.of(Map.of("email", message.to())));
        if (message.replyTo() != null) {
            mail.put("replyTo", Map.of("email", message.replyTo()));
        }
        mail.put("subject", message.subject());
        mail.put("textContent", message.body());
        return JSON.writeValueAsString(mail);
    }

    /** Hata metni müşterinin adresini içerebileceği için loga yalnızca hata kodu yazılır. */
    private static String errorCode(String body) {
        try {
            return JSON.readTree(body).path("code").asText("");
        } catch (JsonProcessingException e) {
            return "";
        }
    }
}
