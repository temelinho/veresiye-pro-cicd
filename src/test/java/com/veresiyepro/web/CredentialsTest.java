package com.veresiyepro.web;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("Credentials - giriş bilgilerinin karşılaştırılması")
class CredentialsTest {

    /** Yalnızca bu testte kullanılan uydurma bilgiler. */
    private final Credentials credentials = new Credentials("deneme", "Uydurma-1ş");

    @Test
    @DisplayName("[FR-16] doğru kullanıcı adı ve parola kabul edilir")
    void acceptsCorrectCredentials() {
        assertThat(credentials.matches("deneme", "Uydurma-1ş")).isTrue();
    }

    @ParameterizedTest(name = "[FR-16] reddedilir: kullanıcı={0}, parola={1}")
    @CsvSource(nullValues = "NULL", ignoreLeadingAndTrailingWhitespace = false, value = {
            "deneme,yanlis",
            "baska,Uydurma-1ş",
            "Deneme,Uydurma-1ş",
            "deneme,uydurma-1ş",
            "deneme,Uydurma-1s",
            "deneme,Uydurma-1ş ",
            "deneme,''",
            "'',Uydurma-1ş",
            "'',''",
            "deneme,NULL",
            "NULL,Uydurma-1ş"
    })
    void rejectsWrongCredentials(String user, String password) {
        assertThat(credentials.matches(user, password)).isFalse();
    }
}
