package com.veresiyepro.agent;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.io.IOException;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

@DisplayName("Senaryo kuralları")
class ScenarioTest {

    @Test
    @DisplayName("Sabit senaryolar okunur ve kurallara uyar")
    void readsFixedScenarios() throws IOException {
        assertThat(Scenario.fixed()).extracting(Scenario::requirement)
                .containsExactly("FR-05", "FR-07", "FR-08", "FR-14", "FR-19");
    }

    @ParameterizedTest(name = "İzin verilir: {0}")
    @ValueSource(strings = {"/health", "/api/customers", "/api/customers/${m}/entries", "/api/customers?q=%C5%9Een"})
    void acceptsApiPaths(String path) {
        assertThat(new Scenario.Step("GET", path, null, 200, null, null).path()).isEqualTo(path);
    }

    @ParameterizedTest(name = "İzin verilmez: {0}")
    @ValueSource(strings = {"http://ornek.com/api/x", "//ornek.com/api/x", "/customers", "/api/../logout", "/api/a b"})
    void rejectsOtherPaths(String path) {
        assertThatIllegalArgumentException().isThrownBy(() -> new Scenario.Step("GET", path, null, 200, null, null));
    }

    @Test
    @DisplayName("Bilinmeyen metot, geçersiz durum ve adımsız senaryo reddedilir")
    void rejectsInvalidScenarios() {
        assertThatIllegalArgumentException()
                .isThrownBy(() -> new Scenario.Step("TRACE", "/health", null, 200, null, null));
        assertThatIllegalArgumentException()
                .isThrownBy(() -> new Scenario.Step("GET", "/health", null, 0, null, null));
        assertThatIllegalArgumentException().isThrownBy(() -> new Scenario("FR-01", "Adımsız", List.of()));
    }
}
