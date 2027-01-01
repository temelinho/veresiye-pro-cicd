package com.veresiyepro.agent;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.net.URI;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

@DisplayName("Senaryoları çalıştırma")
class ScenarioRunnerTest {

    private FakeServer app;

    @BeforeEach
    void start() throws IOException {
        app = new FakeServer();
    }

    @AfterEach
    void stop() {
        app.close();
    }

    private ScenarioResult run(String steps) throws IOException, InterruptedException {
        Scenario scenario = Scenario.JSON.readValue(
                "{\"requirement\": \"FR-01\", \"title\": \"Deneme\", \"steps\": [" + steps + "]}", Scenario.class);
        return new ScenarioRunner(URI.create(app.url()), "esnaf", "parola").run(scenario);
    }

    @Test
    @DisplayName("Saklanan değer sonraki adımın adresinde ve beklentisinde kullanılır")
    void usesSavedValues() throws Exception {
        app.reply(201, "{\"id\": 16}").reply(200, "{\"id\": 16}");

        ScenarioResult result = run("""
                {"method": "POST", "path": "/api/customers", "body": {"fullName": "Ayşe"}, "status": 201,
                 "save": {"musteri": "id"}},
                {"method": "GET", "path": "/api/customers/${musteri}", "status": 200,
                 "expect": {"id": "${musteri}"}}""");

        assertThat(result.problem()).isNull();
        assertThat(app.requests.get(0).body()).isEqualTo("{\"fullName\":\"Ayşe\"}");
        assertThat(app.requests.get(0).authorization()).startsWith("Basic ");
        assertThat(app.requests.get(1).path()).isEqualTo("/api/customers/16");
    }

    @Test
    @DisplayName("Sayılar değerine göre, diziler uzunluğuna göre karşılaştırılır")
    void comparesNumbersAndLengths() throws Exception {
        app.reply(200, "{\"balance\": 100.00}").reply(200, "[{\"amount\": 5}, {}]");

        assertThat(run("""
                {"method": "GET", "path": "/api/a", "status": 200, "expect": {"balance": 100}},
                {"method": "GET", "path": "/api/b", "status": 200, "expect": {"length": 2, "0.amount": 5}}""")
                .passed()).isTrue();
    }

    @Test
    @DisplayName("Sabit metin beklentisi sayıyla eşleşmez")
    void keepsTypesDistinct() throws Exception {
        app.reply(200, "{\"balance\": 0}");

        assertThat(run("""
                {"method": "GET", "path": "/api/a", "status": 200, "expect": {"balance": "0"}}""").passed()).isFalse();
    }

    @Test
    @DisplayName("İlk uyuşmazlıkta durur ve nedenini yazar; bu bir çökme değildir")
    void stopsAtFirstMismatch() throws Exception {
        app.reply(200, "{}");

        ScenarioResult result = run("""
                {"method": "GET", "path": "/api/a", "status": 409},
                {"method": "GET", "path": "/api/b", "status": 200}""");

        assertThat(result.problem()).isEqualTo("1. adım: beklenen durum 409, gelen 200");
        assertThat(result.crashed()).isFalse();
        assertThat(app.requests).hasSize(1);
    }

    @Test
    @DisplayName("500 yanıtı uygulama çökmesi sayılır")
    void marksServerErrorAsCrash() throws Exception {
        app.reply(500, "{\"error\": \"INTERNAL_ERROR\"}");

        assertThat(run("{\"method\": \"GET\", \"path\": \"/api/a\", \"status\": 200}").crashed()).isTrue();
    }

    @Test
    @DisplayName("Uygulama kapalıysa çökme sayılır")
    void marksClosedApplicationAsCrash() throws Exception {
        app.close();

        ScenarioResult result = run("{\"method\": \"GET\", \"path\": \"/api/a\", \"status\": 200}");

        assertThat(result.crashed()).isTrue();
        assertThat(result.problem()).contains("bağlanılamadı");
    }

    @Test
    @DisplayName("Tanımlanmamış değişken senaryoyu başarısız yapar, istek gönderilmez")
    void rejectsUndefinedVariable() throws Exception {
        assertThat(run("{\"method\": \"GET\", \"path\": \"/api/${yok}\", \"status\": 200}").problem())
                .contains("Tanımsız değişken: yok");
        assertThat(app.requests).isEmpty();
    }

    @Test
    @DisplayName("Yerel olmayan adrese bağlanmaz")
    void refusesRemoteApplication() {
        assertThatIllegalArgumentException()
                .isThrownBy(() -> new ScenarioRunner(URI.create("https://example.com"), "a", "b"));
    }
}
