package com.veresiyepro.agent;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

@DisplayName("Eksik test analizi")
class GapAnalysisTest {

    private static final String DOCUMENT = """
            # Gereksinimler

            ## FR-01 · Ekleme

            - Aynı telefon olmaz: `409` (`DUPLICATE_PHONE`).

            ## FR-02 · Silme

            - Borçlu silinmez: `409` (`BALANCE_NOT_ZERO`).
            """;

    @TempDir
    Path tests;

    private GapAnalysis analyse() throws IOException {
        return GapAnalysis.of(Requirement.parse(DOCUMENT), TestSuite.read(tests));
    }

    private void file(String name, String source) throws IOException {
        Files.writeString(tests.resolve(name), source);
    }

    @Test
    @DisplayName("Belgedeki gereksinimler başlık ve hata kodlarıyla okunur")
    void parsesRequirements() {
        List<Requirement> requirements = Requirement.parse(DOCUMENT);

        assertThat(requirements).extracting(Requirement::id).containsExactly("FR-01", "FR-02");
        assertThat(requirements.get(0).title()).isEqualTo("Ekleme");
        assertThat(requirements.get(0).errorCodes()).containsExactly("DUPLICATE_PHONE");
    }

    @Test
    @DisplayName("Gereksinim içermeyen belge sessizce kabul edilmez")
    void rejectsDocumentWithoutRequirements() {
        assertThatIllegalArgumentException().isThrownBy(() -> Requirement.parse("# Boş"));
    }

    @Test
    @DisplayName("Testi olmayan gereksinim ve hiçbir testte geçmeyen hata kodu bulunur")
    void findsGaps() throws IOException {
        file("CustomerTest.java", "@DisplayName(\"[FR-01] telefon\") assertCode(\"DUPLICATE_PHONE\");");

        GapAnalysis gaps = analyse();

        assertThat(gaps.untested()).extracting(Requirement::id).containsExactly("FR-02");
        assertThat(gaps.untestedCodes()).containsExactly("FR-02 · BALANCE_NOT_ZERO");
    }

    @Test
    @DisplayName("Testler dosya adına göre unit, integration ve E2E olarak sayılır")
    void countsTestsByLevel() throws IOException {
        file("ATest.java", "@DisplayName(\"[FR-01] a\") @ParameterizedTest(name = \"[FR-01][FR-02] {0}\")");
        file("BIT.java", "@DisplayName(\"[FR-01] b\")");
        file("CE2E.java", "@DisplayName(\"[FR-02] c\")");
        file("Yardimci.java", "@DisplayName(\"[FR-01] test değil\")");

        TestSuite suite = analyse().suite();

        assertThat(suite.count("FR-01", TestSuite.Level.UNIT)).isEqualTo(2);
        assertThat(suite.count("FR-02", TestSuite.Level.UNIT)).isEqualTo(1);
        assertThat(suite.count("FR-01", TestSuite.Level.INTEGRATION)).isEqualTo(1);
        assertThat(suite.count("FR-02", TestSuite.Level.E2E)).isEqualTo(1);
    }

    @Test
    @DisplayName("Test adında geçen ama belgede olmayan gereksinim kodu bildirilir")
    void reportsUnknownRequirement() throws IOException {
        file("ATest.java", "@DisplayName(\"[FR-99] a\")");

        assertThat(analyse().unknownIds()).containsExactly("FR-99");
    }
}
