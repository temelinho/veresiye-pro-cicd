package com.veresiyepro.util;

import com.veresiyepro.service.ValidationException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DisplayName("Money - tutar ayrıştırma ve biçimlendirme")
class MoneyTest {

    @Nested
    @DisplayName("parseAmount")
    class ParseAmount {

        @ParameterizedTest(name = "[FR-12] \"{0}\" -> {1}")
        @CsvSource(delimiter = '|', value = {
                "1250.50     | 1250.50",
                "1.250,50    | 1250.50",
                "1,250.50    | 1250.50",
                "250,5       | 250.50",
                "1.250       | 1250.00",
                "1.000.000   | 1000000.00",
                "100         | 100.00",
                "₺ 75,25     | 75.25",
                "75,25 TL    | 75.25",
                "+10         | 10.00",
                "0,01        | 0.01",
                "12.50       | 12.50",
                "1000000     | 1000000.00"
        })
        void parsesTurkishAndInternationalFormats(String raw, String expected) {
            BigDecimal value = Money.parseAmount(raw, "amount");

            assertThat(value).isEqualByComparingTo(expected);
            assertThat(value.scale()).isEqualTo(2);
        }

        @ParameterizedTest(name = "[FR-12] geçersiz: \"{0}\"")
        @ValueSource(strings = {"abc", "12a", "-50", "0", "0,00", "12,345", "1.2.3", "1,2,3", "10..5", "1000000,01", "0.125"})
        void rejectsInvalidAmounts(String raw) {
            assertThatThrownBy(() -> Money.parseAmount(raw, "amount"))
                    .isInstanceOf(ValidationException.class)
                    .hasFieldOrPropertyWithValue("field", "amount");
        }

        @ParameterizedTest(name = "[FR-12] boş girdi: \"{0}\"")
        @NullAndEmptySource
        @ValueSource(strings = {"   "})
        void rejectsBlank(String raw) {
            assertThatThrownBy(() -> Money.parseAmount(raw, "amount"))
                    .isInstanceOf(ValidationException.class)
                    .hasMessageContaining("boş");
        }

        @Test
        @DisplayName("[FR-12] negatif tutar için anlaşılır mesaj verir")
        void negativeMessage() {
            assertThatThrownBy(() -> Money.parseAmount("-5", "amount"))
                    .hasMessageContaining("negatif");
        }
    }

    @Nested
    @DisplayName("parseOptional (veresiye limiti)")
    class ParseOptional {

        @ParameterizedTest(name = "[FR-07] boş limit \"{0}\" -> 0")
        @NullAndEmptySource
        void blankIsZero(String raw) {
            assertThat(Money.parseOptional(raw, "creditLimit")).isEqualByComparingTo("0").hasScaleOf(2);
        }

        @Test
        @DisplayName("[FR-07] sıfır limit kabul edilir (limitsiz)")
        void zeroAllowed() {
            assertThat(Money.parseOptional("0", "creditLimit")).isEqualByComparingTo("0");
        }

        @Test
        @DisplayName("[FR-07] negatif limit reddedilir")
        void negativeRejected() {
            assertThatThrownBy(() -> Money.parseOptional("-100", "creditLimit"))
                    .isInstanceOf(ValidationException.class)
                    .hasFieldOrPropertyWithValue("field", "creditLimit");
        }
    }

    @ParameterizedTest(name = "[FR-12] {0} -> \"{1}\"")
    @CsvSource(delimiter = '|', value = {
            "1250.5   | 1.250,50 ₺",
            "0        | 0,00 ₺",
            "1000000  | 1.000.000,00 ₺"
    })
    void formatsInTurkishStyle(String amount, String expected) {
        assertThat(Money.format(new BigDecimal(amount))).isEqualTo(expected);
    }
}
