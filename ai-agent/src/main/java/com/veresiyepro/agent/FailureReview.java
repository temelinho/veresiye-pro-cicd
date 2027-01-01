package com.veresiyepro.agent;

import com.fasterxml.jackson.databind.JsonNode;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.stream.Collectors;

/**
 * Başarısız senaryoları LLM'e yorumlatır: sorun uygulamada mı, senaryoda mı, belgede mi? Yorum yalnızca bilgi verir;
 * pipeline'ın durup durmayacağını değiştirmez.
 */
public final class FailureReview {

    private static final int PER_REQUEST = 3;
    private static final int MAX_EXCHANGE = 600;
    private static final Map<String, String> VERDICTS = Map.of(
            "UYGULAMA_HATASI", "🐞 Uygulama hatası",
            "SENARYO_HATASI", "🤖 Senaryo hatası",
            "BELGE_EKSIGI", "📄 Belge eksiği",
            "BELIRSIZ", "❔ Belirsiz");

    private final LlmClient llm;
    private final Map<String, Requirement> requirements;
    private final String system;
    private final JsonNode schema;

    public FailureReview(LlmClient llm, List<Requirement> requirements, String apiDocument) throws IOException {
        this.llm = llm;
        this.requirements = requirements.stream().collect(Collectors.toMap(Requirement::id, r -> r));
        this.system = Resources.text("/yorum-istemi.md") + "\n\n" + apiDocument;
        this.schema = Scenario.JSON.readTree(Resources.text("/yorum-semasi.json"));
    }

    /** @return başarısız senaryoların yorumları, Markdown olarak */
    public String review(List<ScenarioResult> failures) throws InterruptedException {
        StringBuilder md = new StringBuilder();
        for (int start = 0; start < failures.size(); start += PER_REQUEST) {
            List<ScenarioResult> group = failures.subList(start, Math.min(start + PER_REQUEST, failures.size()));
            Map<Integer, JsonNode> reviews = new TreeMap<>();
            String problem = "LLM bu senaryoyu yorumlamadı";
            try {
                llm.ask(system, describe(group), schema).path("reviews")
                        .forEach(review -> reviews.put(review.path("number").asInt(), review));
            } catch (IOException e) {
                problem = e.getMessage();
            }
            for (int i = 0; i < group.size(); i++) {
                Scenario scenario = group.get(i).scenario();
                JsonNode review = reviews.get(i + 1);
                md.append("**").append(scenario.requirement()).append(" · ").append(scenario.title()).append("**\n\n");
                if (review == null) {
                    md.append("- ⚠️ Yorumlanamadı: ").append(problem).append("\n\n");
                } else {
                    md.append("- **").append(VERDICTS.getOrDefault(review.path("verdict").asText(), "❔ Belirsiz"))
                            .append(":** ").append(line(review, "reason"))
                            .append("\n- **Öneri:** ").append(line(review, "suggestion")).append("\n\n");
                }
            }
        }
        return md.toString();
    }

    private String describe(List<ScenarioResult> group) {
        List<String> parts = new ArrayList<>();
        for (int i = 0; i < group.size(); i++) {
            ScenarioResult result = group.get(i);
            Requirement requirement = requirements.get(result.scenario().requirement());
            String exchanges = result.exchanges().stream().map(FailureReview::shorten)
                    .collect(Collectors.joining("\n"));
            parts.add("# Senaryo " + (i + 1) + ": " + result.scenario().title()
                    + "\n\nGereksinim " + result.scenario().requirement() + ":\n"
                    + (requirement == null ? "belgede yok" : requirement.text())
                    + "\n\nSonuç: " + result.problem()
                    + "\n\nİstekler ve yanıtlar:\n" + exchanges
                    + (result.log().isBlank() ? "" : "\n\nUygulama logu:\n" + result.log()));
        }
        return String.join("\n\n", parts);
    }

    private static String shorten(String text) {
        return text.length() > MAX_EXCHANGE ? text.substring(0, MAX_EXCHANGE) + "… (kısaltıldı)" : text;
    }

    private static String line(JsonNode review, String field) {
        return review.path(field).asText().replaceAll("\\s+", " ").strip();
    }
}
