package com.veresiyepro.util;

import com.veresiyepro.service.ValidationException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DisplayName("PhoneNumbers - telefon normalleştirme")
class PhoneNumbersTest {

    @ParameterizedTest(name = "[FR-01] \"{0}\" -> 05321112233")
    @ValueSource(strings = {
            "05321112233",
            "0532 111 22 33",
            "+90 532 111 22 33",
            "905321112233",
            "5321112233",
            "(0532) 111-22-33"
    })
    void normalizesCommonWritings(String raw) {
        assertThat(PhoneNumbers.normalize(raw)).isEqualTo("05321112233");
    }

    @ParameterizedTest(name = "[FR-01] geçersiz: \"{0}\"")
    @ValueSource(strings = {"02121112233", "0532111223", "053211122334", "abc", "+1 555 1234567", "0532-ABC-2233"})
    void rejectsInvalidNumbers(String raw) {
        assertThatThrownBy(() -> PhoneNumbers.normalize(raw))
                .isInstanceOf(ValidationException.class)
                .hasFieldOrPropertyWithValue("field", "phone");
    }

    @ParameterizedTest(name = "[FR-01] telefon zorunlu değil: \"{0}\"")
    @NullAndEmptySource
    @ValueSource(strings = {"   "})
    void blankMeansNoPhone(String raw) {
        assertThat(PhoneNumbers.normalize(raw)).isNull();
    }
}
