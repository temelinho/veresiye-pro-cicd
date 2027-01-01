package com.veresiyepro.agent;

import java.io.IOException;
import java.net.URI;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;

/**
 * AI test ajanı. Eksik test analizini yapar, sabit senaryoları ve LLM'in ürettiği senaryoları çalışan uygulamada
 * dener, raporu yazar. Çıkış kodu 1 olunca pipeline durur: sabit bir senaryo başarısızsa, uygulamaya ulaşılamıyorsa
 * veya uygulama herhangi bir senaryoda 5xx döndüyse. LLM'in senaryolarındaki diğer hatalar yalnızca rapora yazılır.
 *
 * <p>Ortam değişkenleri: {@code AGENT_BASE_URL}, {@code VERESIYE_USER}, {@code VERESIYE_PASSWORD} (varsayılanlar
 * yerel geliştirme sunucusununkilerdir); {@code LLM_API_KEY}, {@code LLM_MODEL}, {@code LLM_BASE_URL}. Anahtar yoksa
 * yalnızca sabit senaryolar çalışır.
 */
public final class Main {

    private Main() {
    }

    /** @param args args[0]: Veresiye Pro projesinin kök klasörü */
    public static void main(String[] args) throws IOException, InterruptedException {
        Path project = Path.of(args.length > 0 ? args[0] : ".").toAbsolutePath().normalize();
        GapAnalysis gaps = GapAnalysis.of(
                Requirement.parse(Files.readString(project.resolve("docs/requirements.md"))),
                TestSuite.read(project.resolve("src/test/java")));
        StringBuilder report = new StringBuilder("# AI test ajanı raporu\n\n").append(gaps.toMarkdown()).append('\n');
        System.out.printf("Gereksinim: %d, test: %d, testsiz gereksinim: %d, testlerde geçmeyen hata kodu: %d%n",
                gaps.requirements().size(), gaps.suite().tests().size(), gaps.untested().size(),
                gaps.untestedCodes().size());

        boolean success = runScenarios(project, gaps, report);

        Path file = project.resolve("ai-agent/target/ajan-raporu.md");
        Files.createDirectories(file.getParent());
        Files.writeString(file, report);
        System.out.println("Rapor: " + file);
        if (!success) {
            System.exit(1);
        }
    }

    private static boolean runScenarios(Path project, GapAnalysis gaps, StringBuilder report)
            throws IOException, InterruptedException {
        ScenarioRunner runner = new ScenarioRunner(URI.create(env("AGENT_BASE_URL", "http://localhost:8080")),
                env("VERESIYE_USER", "esnaf"), env("VERESIYE_PASSWORD", "gelistirme"));
        try {
            runner.waitUntilReady(Duration.ofSeconds(60));
        } catch (IOException e) {
            System.out.println("HATA: " + e.getMessage());
            report.append("## Sabit senaryolar\n\n❌ ").append(e.getMessage()).append('\n');
            return false;
        }
        List<ScenarioResult> fixed = run(runner, Scenario.fixed());
        report.append("## Sabit senaryolar\n\n").append(ScenarioResult.toMarkdown(fixed));
        List<ScenarioResult> generated = runGeneratedScenarios(project, gaps, runner, report);
        return fixed.stream().allMatch(ScenarioResult::passed)
                && generated.stream().noneMatch(ScenarioResult::crashed);
    }

    private static List<ScenarioResult> runGeneratedScenarios(Path project, GapAnalysis gaps, ScenarioRunner runner,
                                                              StringBuilder report)
            throws IOException, InterruptedException {
        report.append("\n## LLM'in ürettiği senaryolar\n\n");
        String apiKey = env("LLM_API_KEY", null);
        if (apiKey == null) {
            System.out.println("LLM_API_KEY tanımlı değil, yalnızca sabit senaryolar çalıştı");
            report.append("⚠️ `LLM_API_KEY` tanımlı olmadığı için senaryo üretilmedi.\n");
            return List.of();
        }
        LlmClient llm = new LlmClient(env("LLM_BASE_URL", "https://api.groq.com/openai/v1"),
                env("LLM_MODEL", "openai/gpt-oss-120b"), apiKey);
        System.out.println("Senaryolar üretiliyor: " + llm.model());
        var generated = new ScenarioGenerator(llm, Files.readString(project.resolve("docs/api.md"))).generate(gaps);
        generated.problems().forEach(problem -> System.out.println("UYARI: " + problem));

        List<ScenarioResult> results = run(runner, generated.scenarios());
        report.append("Model: `").append(llm.model()).append("`. LLM beklenen sonucu yanlış yazmış olabilir; bu yüzden "
                + "buradaki hatalar incelenecek adaylardır ve uygulama 5xx dönmedikçe pipeline'ı durdurmaz.\n\n");
        generated.problems().forEach(problem -> report.append("- ⚠️ ").append(problem).append('\n'));
        report.append('\n').append(results.isEmpty() ? "Hiç senaryo üretilemedi.\n"
                : ScenarioResult.toMarkdown(results));
        return results;
    }

    private static List<ScenarioResult> run(ScenarioRunner runner, List<Scenario> scenarios)
            throws InterruptedException {
        List<ScenarioResult> results = new ArrayList<>();
        for (Scenario scenario : scenarios) {
            ScenarioResult result = runner.run(scenario);
            results.add(result);
            System.out.printf("[%s] %s · %s%s%n", result.passed() ? "GEÇTİ" : "KALDI", scenario.requirement(),
                    scenario.title(), result.passed() ? "" : " (" + result.problem() + ")");
        }
        return results;
    }

    private static String env(String name, String fallback) {
        String value = System.getenv(name);
        return value == null || value.isBlank() ? fallback : value;
    }
}
