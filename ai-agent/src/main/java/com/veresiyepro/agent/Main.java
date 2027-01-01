package com.veresiyepro.agent;

import java.io.IOException;
import java.net.URI;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

/**
 * AI test ajanı. Eksik test analizini yapar, sabit senaryoları ve LLM'in ürettiği senaryoları çalışan uygulamada
 * dener, başarısız olanları LLM'e yorumlatır ve raporu yazar. Çıkış kodu 1 olunca pipeline durur: sabit bir senaryo başarısızsa, uygulamaya ulaşılamıyorsa
 * veya uygulama herhangi bir senaryoda 5xx döndüyse. LLM'in senaryolarındaki diğer hatalar yalnızca rapora yazılır.
 *
 * <p>Ortam değişkenleri: {@code AGENT_BASE_URL}, {@code VERESIYE_USER}, {@code VERESIYE_PASSWORD} (varsayılanlar
 * yerel geliştirme sunucusununkilerdir); {@code LLM_API_KEY}, {@code LLM_MODEL}, {@code LLM_BASE_URL}. Anahtar yoksa
 * yalnızca sabit senaryolar çalışır. {@code AGENT_APP_LOG} verilirse uygulamanın logu da yorumda kullanılır.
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
        String logFile = env("AGENT_APP_LOG", null);
        AppLog log = new AppLog(logFile == null ? null : project.resolve(logFile));
        List<ScenarioResult> fixed = run(runner, log, Scenario.fixed());
        report.append("## Sabit senaryolar\n\n").append(ScenarioResult.toMarkdown(fixed));

        String apiKey = env("LLM_API_KEY", null);
        if (apiKey == null) {
            System.out.println("LLM_API_KEY tanımlı değil, yalnızca sabit senaryolar çalıştı");
            report.append("\n## LLM\n\n⚠️ `LLM_API_KEY` tanımlı olmadığı için senaryo üretilmedi ve yorum yapılmadı.\n");
            return successful(fixed, List.of());
        }
        LlmClient llm = new LlmClient(env("LLM_BASE_URL", "https://api.groq.com/openai/v1"),
                env("LLM_MODEL", "openai/gpt-oss-120b"), apiKey);
        String apiDocument = Files.readString(project.resolve("docs/api.md"));
        System.out.println("Senaryolar üretiliyor: " + llm.model());
        var scenarios = new ScenarioGenerator(llm, apiDocument).generate(gaps);
        List<ScenarioResult> generated = run(runner, log, scenarios.scenarios());
        reportGenerated(report, llm.model(), scenarios.problems(), generated);

        List<ScenarioResult> failures = Stream.concat(fixed.stream(), generated.stream())
                .filter(result -> !result.passed()).toList();
        if (!failures.isEmpty()) {
            System.out.println("Başarısız senaryolar yorumlanıyor: " + failures.size());
            report.append("\n## Başarısız senaryoların yorumu\n\nBu bölümü LLM yazdı ve yanılabilir. Pipeline'ın durup "
                            + "durmayacağını etkilemez.\n\n")
                    .append(new FailureReview(llm, gaps.requirements(), apiDocument).review(failures));
        }
        return successful(fixed, generated);
    }

    /** Pipeline'ın devam edip etmeyeceği. LLM'in beklentisi yanlış olabileceği için ona yalnızca çökmede güvenilir. */
    static boolean successful(List<ScenarioResult> fixed, List<ScenarioResult> generated) {
        return fixed.stream().allMatch(ScenarioResult::passed)
                && generated.stream().noneMatch(ScenarioResult::crashed);
    }

    private static void reportGenerated(StringBuilder report, String model, List<String> problems,
                                        List<ScenarioResult> results) {
        problems.forEach(problem -> System.out.println("UYARI: " + problem));
        report.append("\n## LLM'in ürettiği senaryolar\n\nModel: `").append(model).append("`. LLM beklenen sonucu yanlış "
                + "yazmış olabilir; bu yüzden buradaki hatalar incelenecek adaylardır ve uygulama 5xx dönmedikçe "
                + "pipeline'ı durdurmaz.\n\n");
        problems.forEach(problem -> report.append("- ⚠️ ").append(problem).append('\n'));
        report.append('\n').append(results.isEmpty() ? "Hiç senaryo üretilemedi.\n"
                : ScenarioResult.toMarkdown(results));
    }

    private static List<ScenarioResult> run(ScenarioRunner runner, AppLog log, List<Scenario> scenarios)
            throws IOException, InterruptedException {
        List<ScenarioResult> results = new ArrayList<>();
        for (Scenario scenario : scenarios) {
            long logPosition = log.position();
            ScenarioResult result = runner.run(scenario);
            if (!result.passed()) {
                Thread.sleep(200);   // uygulama, isteğin logunu yanıttan hemen sonra yazar
                result = result.withLog(log.since(logPosition));
            }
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
