package com.veresiyepro.agent;

import java.io.IOException;
import java.net.URI;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;

/**
 * AI test ajanı. Eksik test analizini yapar, sabit senaryoları çalışan uygulamada dener ve raporu yazar.
 * Sabit bir senaryo başarısız olursa veya uygulamaya ulaşılamazsa çıkış kodu 1 olur ve pipeline durur.
 *
 * <p>Ortam değişkenleri: {@code AGENT_BASE_URL}, {@code VERESIYE_USER}, {@code VERESIYE_PASSWORD}.
 * Varsayılanlar yerel geliştirme sunucusununkilerdir.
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

        boolean success = runFixedScenarios(report);

        Path file = project.resolve("ai-agent/target/ajan-raporu.md");
        Files.createDirectories(file.getParent());
        Files.writeString(file, report);
        System.out.println("Rapor: " + file);
        if (!success) {
            System.exit(1);
        }
    }

    private static boolean runFixedScenarios(StringBuilder report) throws IOException, InterruptedException {
        ScenarioRunner runner = new ScenarioRunner(URI.create(env("AGENT_BASE_URL", "http://localhost:8080")),
                env("VERESIYE_USER", "esnaf"), env("VERESIYE_PASSWORD", "gelistirme"));
        try {
            runner.waitUntilReady(Duration.ofSeconds(60));
        } catch (IOException e) {
            System.out.println("HATA: " + e.getMessage());
            report.append("## Sabit senaryolar\n\n❌ ").append(e.getMessage()).append('\n');
            return false;
        }
        List<ScenarioResult> results = new ArrayList<>();
        for (Scenario scenario : Scenario.fixed()) {
            ScenarioResult result = runner.run(scenario);
            results.add(result);
            System.out.printf("[%s] %s · %s%s%n", result.passed() ? "GEÇTİ" : "KALDI", scenario.requirement(),
                    scenario.title(), result.passed() ? "" : " (" + result.problem() + ")");
        }
        report.append(ScenarioResult.toMarkdown("Sabit senaryolar", results));
        return results.stream().allMatch(ScenarioResult::passed);
    }

    private static String env(String name, String fallback) {
        String value = System.getenv(name);
        return value == null || value.isBlank() ? fallback : value;
    }
}
