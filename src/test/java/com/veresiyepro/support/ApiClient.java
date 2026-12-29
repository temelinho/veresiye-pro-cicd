package com.veresiyepro.support;

import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.math.BigDecimal;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpRequest.BodyPublishers;
import java.net.http.HttpResponse;
import java.net.http.HttpResponse.BodyHandlers;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Base64;
import java.util.Map;

/** REST API'ye gerçek HTTP isteği gönderir. */
public final class ApiClient {

    private static final ObjectMapper MAPPER =
            new ObjectMapper().enable(DeserializationFeature.USE_BIG_DECIMAL_FOR_FLOATS);
    private static final HttpClient HTTP = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build();

    private final String baseUrl;
    private final String authorization;

    public ApiClient(String baseUrl, String user, String password) {
        this.baseUrl = baseUrl;
        this.authorization = user == null ? null : "Basic " + Base64.getEncoder()
                .encodeToString((user + ":" + password).getBytes(StandardCharsets.UTF_8));
    }

    /** @param body gövdesiz yanıtta null */
    public record Response(int status, JsonNode body, HttpResponse<String> raw) {

        public String text(String field) {
            return body.path(field).isNull() ? null : body.path(field).asText();
        }

        public BigDecimal number(String field) {
            return body.path(field).decimalValue();
        }
    }

    public Response get(String path) {
        return send("GET", path, null);
    }

    public Response post(String path, Map<String, ?> body) {
        return send("POST", path, json(body));
    }

    public Response put(String path, Map<String, ?> body) {
        return send("PUT", path, json(body));
    }

    public Response delete(String path) {
        return send("DELETE", path, null);
    }

    /** @param body gövdenin ham metni; bozuk JSON göndermek için de kullanılır */
    public Response send(String method, String path, String body) {
        HttpRequest.Builder request = HttpRequest.newBuilder(URI.create(baseUrl + path))
                .timeout(Duration.ofSeconds(60))
                .header("Content-Type", "application/json")
                .method(method, body == null ? BodyPublishers.noBody() : BodyPublishers.ofString(body));
        if (authorization != null) {
            request.header("Authorization", authorization);
        }
        try {
            HttpResponse<String> response = HTTP.send(request.build(), BodyHandlers.ofString());
            String text = response.body();
            return new Response(response.statusCode(), text.isEmpty() ? null : MAPPER.readTree(text), response);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException(e);
        }
    }

    public long createCustomer(Map<String, ?> body) {
        Response created = post("/api/customers", body);
        if (created.status() != 201) {
            throw new IllegalStateException("Müşteri oluşturulamadı: " + created.body());
        }
        return created.body().path("id").asLong();
    }

    /** @return kaydedilen hareketin numarası */
    public long addEntry(long customerId, String type, String amount) {
        Response created = post("/api/customers/" + customerId + "/entries", Map.of("type", type, "amount", amount));
        if (created.status() != 201) {
            throw new IllegalStateException("Hareket kaydedilemedi: " + created.body());
        }
        return created.body().path("entry").path("id").asLong();
    }

    private static String json(Map<String, ?> body) {
        try {
            return MAPPER.writeValueAsString(body);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
