package com.veresiyepro.agent;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("LLM ile senaryo üretme")
class ScenarioGeneratorTest {

    private static final String STEP = """
            {"method": "POST", "path": "%s", "status": 201, "body": [{"name": "fullName", "value": "Ayşe"}],
             "expect": [{"name": "balance", "value": 0}], "save": [{"variable": "m", "field": "id"}]}""";

    private static Requirement requirement(String id, String... codes) {
        return new Requirement(id, "Başlık " + id, "- Kural " + id, Set.of(codes));
    }

    private static GapAnalysis gaps(TestSuite suite, Requirement... requirements) {
        return GapAnalysis.of(List.of(requirements), suite);
    }

    private static String scenario(String requirement, String path) {
        return "{\"requirement\": \"" + requirement + "\", \"title\": \"Senaryo\", \"steps\": ["
                + STEP.formatted(path) + "]}";
    }

    private static ScenarioGenerator.Generated generate(FakeServer llm, GapAnalysis gaps)
            throws IOException, InterruptedException {
        return new ScenarioGenerator(llm.llm(), "API belgesi").generate(gaps);
    }

    @Test
    @DisplayName("LLM'in yanıtı çalıştırılabilir senaryoya çevrilir")
    void convertsAnswer() throws Exception {
        try (FakeServer llm = new FakeServer()) {
            llm.answer("{\"scenarios\": [" + scenario("FR-01", "/api/customers") + "]}");

            var generated = generate(llm, gaps(new TestSuite(List.of(), ""), requirement("FR-01")));

            Scenario.Step step = generated.scenarios().get(0).steps().get(0);
            assertThat(generated.problems()).isEmpty();
            assertThat(step.body()).hasToString("{\"fullName\":\"Ayşe\"}");
            assertThat(step.expect().get("balance").asInt()).isZero();
            assertThat(step.save()).containsEntry("m", "id");
        }
    }

    @Test
    @DisplayName("İzinsiz adres ve istenmeyen gereksinim atlanır, geçerli senaryo kalır")
    void skipsInvalidScenarios() throws Exception {
        try (FakeServer llm = new FakeServer()) {
            llm.answer("{\"scenarios\": [" + scenario("FR-01", "http://example.com/") + ","
                    + scenario("FR-99", "/api/customers") + "," + scenario("FR-01", "/api/customers") + "]}");

            var generated = generate(llm, gaps(new TestSuite(List.of(), ""), requirement("FR-01")));

            assertThat(generated.scenarios()).hasSize(1);
            assertThat(generated.problems()).hasSize(2);
        }
    }

    @Test
    @DisplayName("Önce test edilmemiş hata kodu olan, sonra testi az olan sorulur; denenemeyenler sorulmaz")
    void asksLeastTestedFirst() throws Exception {
        TestSuite suite = new TestSuite(List.of(new TestSuite.TestCase(TestSuite.Level.UNIT, "ATest", "[FR-01] eski",
                Set.of("FR-01"))), "");
        try (FakeServer llm = new FakeServer()) {
            llm.answer("{\"scenarios\": []}");

            generate(llm, gaps(suite, requirement("FR-01"), requirement("FR-02"), requirement("FR-15"),
                    requirement("FR-03", "NO_DEBT")));

            assertThat(llm.requests).hasSize(3);
            assertThat(llm.requests.get(0).body()).contains("Başlık FR-03", "NO_DEBT");
            assertThat(llm.requests.get(1).body()).contains("Başlık FR-02");
            assertThat(llm.requests.get(2).body()).contains("Başlık FR-01", "[FR-01] eski");
        }
    }

    @Test
    @DisplayName("Bir istek başarısız olursa diğer gereksinimler yine sorulur")
    void continuesAfterFailedRequest() throws Exception {
        try (FakeServer llm = new FakeServer()) {
            llm.reply(401, "{\"error\": {\"message\": \"geçersiz\"}}")
                    .answer("{\"scenarios\": [" + scenario("FR-02", "/api/customers") + "]}");

            var generated = generate(llm,
                    gaps(new TestSuite(List.of(), ""), requirement("FR-01"), requirement("FR-02")));

            assertThat(generated.scenarios()).extracting(Scenario::requirement).containsExactly("FR-02");
            assertThat(generated.problems()).containsExactly("FR-01: LLM isteği reddetti (401): geçersiz");
        }
    }
}
