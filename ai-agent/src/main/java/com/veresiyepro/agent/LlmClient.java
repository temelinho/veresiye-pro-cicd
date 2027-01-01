package com.veresiyepro.agent;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpRequest.BodyPublishers;
import java.net.http.HttpResponse;
import java.net.http.HttpResponse.BodyHandlers;
import java.time.Duration;
import java.util.List;
import java.util.Map;

/** OpenAI uyumlu sohbet API'si istemcisi. Groq, Gemini ve Ollama aynı biçimi kullanır; yalnızca ayarlar değişir. */
public final class LlmClient {

    private static final int MAX_ATTEMPTS = 6;
    private static final int MAX_WAIT_SECONDS = 90;
    /** Groq'un ücretsiz sınırı dakikada 8.000 token'dır; istek ve yanıt birlikte buna sığmalıdır. */
    private static final int MAX_ANSWER_TOKENS = 4500;

    private final HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build();
    private final URI endpoint;
    private final String model;
    private final String apiKey;

    /** @param baseUrl ör. {@code https://api.groq.com/openai/v1} */
    public LlmClient(String baseUrl, String model, String apiKey) {
        this.endpoint = URI.create(baseUrl.replaceAll("/+$", "") + "/chat/completions");
        this.model = model;
        this.apiKey = apiKey;
    }

    public String model() {
        return model;
    }

    /**
     * Yanıtı verilen JSON şemasına uymak zorunda olan bir istek gönderir.
     *
     * @throws IOException LLM'e ulaşılamadı, istek reddedildi veya yanıt kullanılamıyor
     */
    public JsonNode ask(String system, String user, JsonNode schema) throws IOException, InterruptedException {
        String body = Scenario.JSON.writeValueAsString(Map.of(
                "model", model,
                "messages", List.of(Map.of("role", "system", "content", system),
                        Map.of("role", "user", "content", user)),
                "max_completion_tokens", MAX_ANSWER_TOKENS,
                "response_format", Map.of("type", "json_schema", "json_schema",
                        Map.of("name", "yanit", "strict", true, "schema", schema))));
        HttpResponse<String> response = sendWithRetry(body);
        try {
            JsonNode answer = Scenario.JSON.readTree(response.body());
            if (response.statusCode() != 200) {
                if (response.statusCode() == 429) {
                    throw new IOException("LLM kullanım sınırı doldu");
                }
                String reason = answer.at("/error/message").asText("açıklama yok")
                        .replaceAll("\\b(org|gsk)_\\w+", "***");   // rapor herkese açık olabilir
                throw new IOException("LLM isteği reddetti (" + response.statusCode() + "): "
                        + (reason.length() > 200 ? reason.substring(0, 200) + "…" : reason));
            }
            JsonNode choice = answer.at("/choices/0");
            if (choice.path("finish_reason").asText().equals("length")) {
                throw new IOException("LLM yanıtı token sınırında yarım kaldı");
            }
            return Scenario.JSON.readTree(choice.at("/message/content").asText());
        } catch (JsonProcessingException e) {   // mesajı yanıtın içeriğini taşıyabilir, rapora yazılmaz
            throw new IOException("LLM yanıtı JSON değil (durum " + response.statusCode() + ")");
        }
    }

    /**
     * Dakikalık sınır aşılınca (429) sunucunun istediği kadar bekleyip yeniden dener. 400 bir kez yinelenir: model
     * bazen şemaya uymayan yanıt üretir ve sunucu bunu 400 ile bildirir.
     */
    private HttpResponse<String> sendWithRetry(String body) throws IOException, InterruptedException {
        HttpRequest request = HttpRequest.newBuilder(endpoint)
                .timeout(Duration.ofSeconds(90))
                .header("Authorization", "Bearer " + apiKey)
                .header("Content-Type", "application/json")
                .POST(BodyPublishers.ofString(body))
                .build();
        boolean repeated = false;
        for (int attempt = 1; ; attempt++) {
            HttpResponse<String> response;
            try {
                response = http.send(request, BodyHandlers.ofString());
            } catch (IOException e) {
                throw new IOException("LLM'e ulaşılamadı: " + endpoint.getHost(), e);
            }
            if (response.statusCode() == 400 && !repeated) {
                repeated = true;
                continue;
            }
            double wait = retryAfter(response);
            if (response.statusCode() != 429 || attempt == MAX_ATTEMPTS || wait > MAX_WAIT_SECONDS) {
                return response;
            }
            System.out.printf("LLM dakikalık sınırı doldu, %.0f saniye bekleniyor%n", Math.ceil(wait));
            Thread.sleep((long) (wait * 1000) + 500);
        }
    }

    private static double retryAfter(HttpResponse<?> response) {
        try {
            return Math.max(0, Double.parseDouble(response.headers().firstValue("retry-after").orElse("30")));
        } catch (NumberFormatException e) {
            return 30;
        }
    }
}
