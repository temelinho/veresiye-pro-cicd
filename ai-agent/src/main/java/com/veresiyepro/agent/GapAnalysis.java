package com.veresiyepro.agent;

import com.veresiyepro.agent.TestSuite.Level;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;

/**
 * Gereksinimlerle testleri karşılaştırıp eksikleri bulur. LLM kullanmaz; sonucu her çalışmada aynıdır.
 *
 * @param untested      hiçbir testin adında geçmeyen gereksinimler
 * @param untestedCodes belgede olup hiçbir testte geçmeyen hata kodları, ör. "FR-19 · NO_SHOP_PROFILE"
 * @param unknownIds    test adlarında geçip belgede olmayan gereksinim kodları
 */
public record GapAnalysis(List<Requirement> requirements, TestSuite suite, List<Requirement> untested,
                          List<String> untestedCodes, Set<String> unknownIds) {

    public static GapAnalysis of(List<Requirement> requirements, TestSuite suite) {
        List<Requirement> untested = new ArrayList<>();
        List<String> untestedCodes = new ArrayList<>();
        Set<String> unknownIds = new TreeSet<>();
        suite.tests().forEach(test -> unknownIds.addAll(test.requirements()));
        for (Requirement requirement : requirements) {
            if (!unknownIds.remove(requirement.id())) {
                untested.add(requirement);
            }
            requirement.errorCodes().stream().filter(code -> !suite.mentions(code))
                    .forEach(code -> untestedCodes.add(requirement.id() + " · " + code));
        }
        return new GapAnalysis(requirements, suite, untested, untestedCodes, unknownIds);
    }

    public String toMarkdown() {
        StringBuilder md = new StringBuilder("""
                ## Eksik test analizi

                Sayılar, test metodu sayısıdır; test adındaki `[FR-xx]` kodundan bulunur. Kodun geçmesi, gereksinimin
                her durumunun denendiği anlamına gelmez. Testlerde geçmeyen hata kodları ise incelenecek adaylardır:
                davranış, kodun adı yazılmadan denenmiş olabilir.

                | Gereksinim | Unit | Integration | E2E |
                |---|---|---|---|
                """);
        for (Requirement r : requirements) {
            md.append("| ").append(r.id()).append(" · ").append(r.title());
            for (Level level : Level.values()) {
                long count = suite.count(r.id(), level);
                md.append(" | ").append(count == 0 ? "-" : count);
            }
            md.append(" |\n");
        }
        section(md, "Hiç testi olmayan gereksinimler",
                untested.stream().map(r -> r.id() + " · " + r.title()).toList());
        section(md, "Hiçbir testte geçmeyen hata kodları", untestedCodes);
        section(md, "Belgede olmayan ama testlerde geçen gereksinim kodları", List.copyOf(unknownIds));
        return md.toString();
    }

    private static void section(StringBuilder md, String title, List<String> items) {
        md.append("\n**").append(title).append(":** ");
        if (items.isEmpty()) {
            md.append("yok\n");
        } else {
            md.append(items.size()).append("\n\n");
            items.forEach(item -> md.append("- ").append(item).append('\n'));
        }
    }
}
