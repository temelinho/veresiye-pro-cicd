package com.veresiyepro.util;

import com.veresiyepro.service.ValidationException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DisplayName("Emails - e-posta doğrulama")
class EmailsTest {

    /** Son iki örnek, maile gizlice başka alıcı ekleme denemesidir. */
    @ParameterizedTest(name = "[FR-17] geçersiz e-posta: \"{0}\"")
    @ValueSource(strings = {
            "a@b",
            "a..b@c.com",
            "a@b.com,c@d.com",
            "a@b.com\r\nBcc: baskasi@ornek.com"
    })
    void rejectsInvalidAddresses(String raw) {
        assertThatThrownBy(() -> Emails.normalize(raw))
                .isInstanceOf(ValidationException.class)
                .hasFieldOrPropertyWithValue("field", "email");
    }
}
