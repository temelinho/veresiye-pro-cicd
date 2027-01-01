package com.veresiyepro.agent;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ObjectNode;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

/** Gereksinim metinlerinden LLM ile yeni test senaryoları üretir. Önce en az test edilmiş gereksinimlere bakar. */
public final class ScenarioGenerator {

    private static final int MAX_REQUIREMENTS = 8;
    /**
     * Burada denenemeyenler: FR-10'daki genel toplamları diğer senaryoların kayıtları da değiştirir; FR-11
     * veritabanının kapanmasını, FR-16 girişsiz istek gönderilmesini ister; FR-15 yalnızca web arayüzündedir.
     */
    private static final Set<String> NOT_TESTABLE = Set.of("FR-10", "FR-11", "FR-15", "FR-16");

    /**
     * @param scenarios çalıştırılabilecek senaryolar
     * @param problems  atlanan senaryolar ve yanıt alınamayan istekler
     */
    public record Generated(List<Scenario> scenarios, List<String> problems) {
    }

    private final LlmClient llm;
    private final String system;
    private final JsonNode schema;

    public ScenarioGenerator(LlmClient llm, String apiDocument) throws IOException {
        this.llm = llm;
        this.system = resource("/senaryo-istemi.md") + "\n\n" + apiDocument;
        this.schema = Scenario.JSON.readTree(resource("/senaryo-semasi.json"));
    }

    public Generated generate(GapAnalysis gaps) throws InterruptedException {
        List<Requirement> targets = targets(gaps);
        List<Scenario> scenarios = new ArrayList<>();
        List<String> problems = new ArrayList<>();
        for (Requirement target : targets) {   // tek tek sorulur; birlikte sorulunca yanıt token sınırına takılıyor
            try {
                for (JsonNode item : llm.ask(system, describe(target, gaps), schema).path("scenarios")) {
                    try {
                        scenarios.add(toScenario(item, target));
                    } catch (IllegalArgumentException e) {
                        problems.add(target.id() + ": kurallara uymayan senaryo atlandı: " + e.getMessage());
                    }
                }
            } catch (IOException e) {
                problems.add(target.id() + ": " + e.getMessage());
            }
        }
        return new Generated(scenarios, problems);
    }

    /** Testlerde geçmeyen hata kodu olanlar önce gelir, sonra testi en az olanlar. */
    private static List<Requirement> targets(GapAnalysis gaps) {
        return gaps.requirements().stream()
                .filter(r -> !NOT_TESTABLE.contains(r.id()))
                .sorted(Comparator.<Requirement>comparingInt(r -> -untestedCodes(r, gaps).size())
                        .thenComparingLong(r -> gaps.suite().tests().stream()
                                .filter(t -> t.requirements().contains(r.id())).count()))
                .limit(MAX_REQUIREMENTS)
                .toList();
    }

    private static List<String> untestedCodes(Requirement requirement, GapAnalysis gaps) {
        return requirement.errorCodes().stream().filter(code -> !gaps.suite().mentions(code)).toList();
    }

    private static String describe(Requirement r, GapAnalysis gaps) {
        StringBuilder text = new StringBuilder("Şu gereksinim için 2 senaryo yaz.\n\n## ")
                .append(r.id()).append(" · ").append(r.title()).append("\n\n").append(r.text())
                .append("\n\nGerekirse şu telefonları kullan, her müşteriye farklı birini ver: ").append(phones(r))
                .append("\n\nZaten test edilenler, bunları yineleme:\n");
        gaps.suite().tests().stream().filter(t -> t.requirements().contains(r.id()))
                .forEach(t -> text.append("- ").append(t.name()).append('\n'));
        List<String> codes = untestedCodes(r, gaps);
        if (!codes.isEmpty()) {
            text.append("Hiçbir testte geçmeyen hata kodları: ").append(String.join(", ", codes)).append('\n');
        }
        return text.toString();
    }

    /** Her gereksinime ayrı numaralar verilir; yoksa senaryolar birbirinin telefonuna takılır. */
    private static String phones(Requirement requirement) {
        int number = Integer.parseInt(requirement.id().substring("FR-".length()));
        return IntStream.rangeClosed(1, 8).mapToObj(i -> "0532%03d%04d".formatted(number, i))
                .collect(Collectors.joining(", "));
    }

    private static Scenario toScenario(JsonNode item, Requirement target) {
        String requirement = item.path("requirement").asText();
        if (!requirement.equals(target.id())) {
            throw new IllegalArgumentException("İstenmeyen gereksinim: " + requirement);
        }
        List<Scenario.Step> steps = new ArrayList<>();
        for (JsonNode step : item.path("steps")) {
            ObjectNode body = null;
            if (step.path("body").isArray()) {
                body = Scenario.JSON.createObjectNode();
                for (JsonNode field : step.path("body")) {
                    body.set(field.path("name").asText(), field.path("value"));
                }
            }
            Map<String, JsonNode> expect = new LinkedHashMap<>();
            step.path("expect").forEach(e -> expect.put(e.path("name").asText(), e.path("value")));
            Map<String, String> save = new LinkedHashMap<>();
            step.path("save").forEach(s -> save.put(s.path("variable").asText(), s.path("field").asText()));
            steps.add(new Scenario.Step(step.path("method").asText(), step.path("path").asText(), body,
                    step.path("status").asInt(), expect, save));
        }
        return new Scenario(requirement, item.path("title").asText().replaceAll("\\s+", " ").strip(), steps);
    }

    private static String resource(String name) throws IOException {
        try (var file = ScenarioGenerator.class.getResourceAsStream(name)) {
            return new String(file.readAllBytes(), StandardCharsets.UTF_8);
        }
    }
}
