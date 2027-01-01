package com.veresiyepro.agent;

import com.fasterxml.jackson.databind.JsonNode;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.io.IOException;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIOException;

@DisplayName("LLM istemcisi")
class LlmClientTest {

    private FakeServer server;

    @BeforeEach
    void start() throws IOException {
        server = new FakeServer();
    }

    @AfterEach
    void stop() {
        server.close();
    }

    private JsonNode ask() throws IOException, InterruptedException {
        return server.llm().ask("sistem", "soru", Scenario.JSON.createObjectNode());
    }

    @Test
    @DisplayName("İstek modeli, anahtarı ve zorunlu şemayı taşır; yanıt JSON olarak döner")
    void sendsRequest() throws Exception {
        server.answer("{\"sonuc\": 1}");

        assertThat(ask().path("sonuc").asInt()).isEqualTo(1);

        FakeServer.Request request = server.requests.get(0);
        JsonNode body = Scenario.JSON.readTree(request.body());
        assertThat(request.path()).isEqualTo("/v1/chat/completions");
        assertThat(request.authorization()).isEqualTo("Bearer test-anahtari");
        assertThat(body.path("model").asText()).isEqualTo("test-modeli");
        assertThat(body.at("/response_format/json_schema/strict").asBoolean()).isTrue();
    }

    @Test
    @DisplayName("Dakikalık sınır aşılınca bekleyip yeniden dener")
    void retriesAfterRateLimit() throws Exception {
        server.reply(429, "{}").answer("{\"sonuc\": 1}");

        assertThat(ask().path("sonuc").asInt()).isEqualTo(1);
        assertThat(server.requests).hasSize(2);
    }

    @Test
    @DisplayName("Reddedilen istek bir kez yinelenir; hatadaki hesap kimliği ve anahtar gizlenir")
    void repeatsRejectedRequestOnce() {
        server.reply(400, "{\"error\": {\"message\": \"org_01abc gsk_xyz hatalı\"}}");

        assertThatIOException().isThrownBy(this::ask).withMessage("LLM isteği reddetti (400): *** *** hatalı");
        assertThat(server.requests).hasSize(2);
    }

    @Test
    @DisplayName("Yarım kalan yanıt kullanılmaz")
    void rejectsTruncatedAnswer() {
        server.reply(200, "{\"choices\": [{\"finish_reason\": \"length\", \"message\": {\"content\": \"{}\"}}]}");

        assertThatIOException().isThrownBy(this::ask).withMessageContaining("yarım kaldı");
    }

    @Test
    @DisplayName("JSON olmayan yanıt ve kapalı sunucu anlaşılır hata verir")
    void reportsUnusableServer() {
        server.reply(502, "<html>");
        assertThatIOException().isThrownBy(this::ask).withMessageContaining("JSON değil (durum 502)");

        server.close();
        assertThatIOException().isThrownBy(this::ask).withMessage("LLM'e ulaşılamadı: localhost");
    }
}
