package com.veresiyepro.agent;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

/** AI test ajanı. Şimdilik yalnızca eksik test analizini yapar. */
public final class Main {

    private Main() {
    }

    /** @param args args[0]: Veresiye Pro projesinin kök klasörü */
    public static void main(String[] args) throws IOException {
        Path project = Path.of(args.length > 0 ? args[0] : ".").toAbsolutePath().normalize();
        GapAnalysis gaps = GapAnalysis.of(
                Requirement.parse(Files.readString(project.resolve("docs/requirements.md"))),
                TestSuite.read(project.resolve("src/test/java")));

        Path report = project.resolve("ai-agent/target/ajan-raporu.md");
        Files.createDirectories(report.getParent());
        Files.writeString(report, "# AI test ajanı raporu\n\n" + gaps.toMarkdown());
        System.out.printf("Gereksinim: %d, test: %d, testsiz gereksinim: %d, denenmeyen hata kodu: %d%nRapor: %s%n",
                gaps.requirements().size(), gaps.suite().tests().size(), gaps.untested().size(),
                gaps.untestedCodes().size(), report);
    }
}
