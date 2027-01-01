package com.veresiyepro.agent;

import java.util.List;

/**
 * @param exchanges gönderilen istekler ve alınan yanıtlar
 * @param problem   ilk uyuşmazlığın açıklaması; senaryo geçtiyse null
 * @param crashed   uygulama beklenmeyen bir 5xx döndü veya kapandı
 * @param log       senaryo sırasında uygulamanın yazdığı log; bilinmiyorsa boş
 */
public record ScenarioResult(Scenario scenario, List<String> exchanges, String problem, boolean crashed,
                             String log) {

    public ScenarioResult withLog(String log) {
        return new ScenarioResult(scenario, exchanges, problem, crashed, log);
    }

    public boolean passed() {
        return problem == null;
    }

    public static String toMarkdown(List<ScenarioResult> results) {
        long passed = results.stream().filter(ScenarioResult::passed).count();
        StringBuilder md = new StringBuilder(passed + "/" + results.size() + " geçti\n\n"
                + "| Gereksinim | Senaryo | Sonuç |\n|---|---|---|\n");
        for (ScenarioResult r : results) {
            md.append("| ").append(r.scenario.requirement()).append(" | ")
                    .append(r.scenario.title().replace("|", "\\|")).append(" | ")
                    .append(r.passed() ? "✅" : r.crashed ? "❌ Uygulama hatası" : "❌").append(" |\n");
        }
        results.stream().filter(r -> !r.passed()).forEach(r -> md
                .append("\n**").append(r.scenario.requirement()).append(" · ").append(r.scenario.title()).append("**\n\n")
                .append(r.problem).append("\n\n```\n").append(String.join("\n", r.exchanges)).append("\n```\n"));
        return md.toString();
    }
}
