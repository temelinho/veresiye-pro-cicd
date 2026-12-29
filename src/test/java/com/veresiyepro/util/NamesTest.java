package com.veresiyepro.util;

import com.veresiyepro.service.ValidationException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DisplayName("Names - müşteri adı ve Türkçe arama")
class NamesTest {

    @Test
    @DisplayName("[FR-01] fazla boşlukları temizler")
    void collapsesWhitespace() {
        assertThat(Names.normalize("   Ayşe    Yılmaz  ")).isEqualTo("Ayşe Yılmaz");
    }

    @ParameterizedTest(name = "[FR-01] geçersiz ad: \"{0}\"")
    @NullAndEmptySource
    @ValueSource(strings = {"  ", "A", "12345", "A1", "--"})
    void rejectsInvalidNames(String raw) {
        assertThatThrownBy(() -> Names.normalize(raw))
                .isInstanceOf(ValidationException.class)
                .hasFieldOrPropertyWithValue("field", "fullName");
    }

    // Karakterin kendisi test adına yazılmaz; yoksa XML raporu bozulabilir
    @ParameterizedTest(name = "[FR-01] ad içinde kontrol karakteri reddedilir: kod {0}")
    @ValueSource(ints = {0, 7, 27, 127})
    void rejectsControlCharacters(int code) {
        assertThatThrownBy(() -> Names.normalize("Ayşe" + (char) code + "Yılmaz"))
                .isInstanceOf(ValidationException.class)
                .hasFieldOrPropertyWithValue("field", "fullName");
    }

    @Test
    @DisplayName("[FR-01] 100 karakter sınırı (sınır değer analizi)")
    void lengthBoundary() {
        assertThat(Names.normalize("a".repeat(100))).hasSize(100);
        assertThatThrownBy(() -> Names.normalize("a".repeat(101))).isInstanceOf(ValidationException.class);
    }

    @ParameterizedTest(name = "[FR-03] \"{0}\" içinde \"{1}\" aranırsa -> {2}")
    @CsvSource({
            "IŞIK Bakkal,    ışık,   true",
            "İlker Demir,    ilker,  true",
            "Işıl Çelik,     IŞIL,   true",
            "Işıl Çelik,     isil,   false",
            "Mehmet Öztürk,  ÖZTÜRK, true",
            "Mehmet Öztürk,  ahmet,  false"
    })
    void turkishCaseInsensitiveSearch(String text, String query, boolean expected) {
        assertThat(Names.containsIgnoreCase(text, query)).isEqualTo(expected);
    }

    @Test
    @DisplayName("[FR-03] boş arama her şeyle eşleşir")
    void blankQueryMatchesAll() {
        assertThat(Names.containsIgnoreCase("Ali", null)).isTrue();
        assertThat(Names.containsIgnoreCase("Ali", "  ")).isTrue();
    }
}
