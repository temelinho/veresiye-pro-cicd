package com.veresiyepro.agent;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("Başarısız senaryoların yorumu ve durdurma kuralı")
class FailureReviewTest {

    private static ScenarioResult result(String title, String problem, boolean crashed) {
        Scenario scenario = new Scenario("FR-01", title,
                List.of(new Scenario.Step("GET", "/api/customers", null, 200, null, null)));
        return new ScenarioResult(scenario, List.of("GET /api/customers\n  → 500"), problem, crashed, "");
    }

    private static String review(FakeServer llm, ScenarioResult... failures) throws Exception {
        return new FailureReview(llm.llm(), List.of(new Requirement("FR-01", "Ekleme", "- Kural metni", Set.of())),
                "API belgesi").review(List.of(failures));
    }

    @Test
    @DisplayName("LLM'e gereksinim, yanıtlar ve log gider; karar rapora yazılır")
    void reviewsFailure() throws Exception {
        try (FakeServer llm = new FakeServer()) {
            llm.answer("""
                    {"reviews": [{"number": 1, "verdict": "UYGULAMA_HATASI", "reason": "Kural\\nçiğnendi",
                                  "suggestion": "Düzelt"}]}""");

            String markdown = review(llm, result("Çöktü", "1. adım: gelen 500", true).withLog("SEVERE: hata izi"));

            assertThat(markdown).contains("FR-01 · Çöktü", "Uygulama hatası:** Kural çiğnendi", "Öneri:** Düzelt");
            assertThat(llm.requests.get(0).body())
                    .contains("Kural metni", "1. adım: gelen 500", "→ 500", "SEVERE: hata izi");
        }
    }

    @Test
    @DisplayName("LLM'in atladığı ve yanıt alınamayan senaryolar raporda belirtilir")
    void reportsMissingReviews() throws Exception {
        try (FakeServer llm = new FakeServer()) {
            llm.answer("{\"reviews\": []}").reply(401, "{\"error\": {\"message\": \"geçersiz\"}}");
            ScenarioResult failure = result("Kaldı", "sorun", false);

            assertThat(review(llm, failure, failure, failure, failure))
                    .containsOnlyOnce("Yorumlanamadı: LLM isteği reddetti (401): geçersiz")
                    .contains("Yorumlanamadı: LLM bu senaryoyu yorumlamadı");
        }
    }

    @Test
    @DisplayName("Logdan yalnızca senaryo sırasında yazılanlar, hata izinden uygulamanın satırları okunur")
    void readsNewLogLines(@TempDir Path folder) throws IOException {
        Path file = Files.writeString(folder.resolve("app.log"), "eski satır\n");
        AppLog log = new AppLog(file);
        long position = log.position();
        Files.writeString(file, "SEVERE: yeni\n\tat org.apache.Tomcat.x(T.java)\n\tat com.veresiyepro.A.b(A.java:5)\n",
                StandardOpenOption.APPEND);

        assertThat(log.since(position)).isEqualTo("SEVERE: yeni\n\tat com.veresiyepro.A.b(A.java:5)");
        assertThat(new AppLog(null).since(0)).isEmpty();
    }

    @Test
    @DisplayName("Sabit senaryo hatası ve herhangi bir çökme durdurur; LLM senaryosundaki uyuşmazlık durdurmaz")
    void appliesStopRule() {
        List<ScenarioResult> passed = List.of(result("a", null, false));
        List<ScenarioResult> failed = List.of(result("a", "uyuşmazlık", false));
        List<ScenarioResult> crashed = List.of(result("a", "500", true));

        assertThat(Main.successful(passed, passed)).isTrue();
        assertThat(Main.successful(passed, failed)).isTrue();
        assertThat(Main.successful(failed, passed)).isFalse();
        assertThat(Main.successful(passed, crashed)).isFalse();
    }
}
