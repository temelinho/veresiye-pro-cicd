package com.veresiyepro.e2e;

import com.veresiyepro.e2e.pages.CustomerCardPage;
import com.veresiyepro.e2e.pages.CustomerListPage;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("E2E: veresiye ve tahsilat")
class LedgerE2E extends BrowserTest {

    @Test
    @DisplayName("[FR-04][FR-05][FR-08] müşteri eklenir, borçlanır, öder, hesabı kapanır ve silinir")
    void fullCustomerStory() {
        CustomerCardPage card = login().addCustomer("Hikâye Müşterisi", "", "", "2.000").open("Hikâye Müşterisi");

        card.writeDebt("1.250,50", "Haftalık alışveriş");
        assertThat(card.balance()).isEqualTo("1.250,50 ₺");
        assertThat(card.remainingLimit()).isEqualTo("749,50 ₺");

        card.takePayment("250,50");
        assertThat(card.balance()).isEqualTo("1.000,00 ₺");
        assertThat(card.entryAmounts()).containsExactly("-250,50 ₺", "+1.250,50 ₺");

        CustomerListPage home = card.backToList();
        assertThat(home.rowOf("Hikâye Müşterisi")).contains("Borçlu", "1.000,00 ₺");

        card = home.open("Hikâye Müşterisi").deleteExpectingRefusal();
        assertThat(card.flashError()).contains("1.000,00");

        home = card.takePayment("1000").delete();
        assertThat(home.successMessage()).isEqualTo("Hikâye Müşterisi silindi.");
        assertThat(home.names()).doesNotContain("Hikâye Müşterisi");
    }

    @Test
    @DisplayName("[FR-05][FR-07] limit aşımı ve fazla tahsilat uyarı verir, bakiye değişmez")
    void warnsAboutLimitAndOverpayment() {
        long id = api.createCustomer(Map.of("fullName", "Limiti Dolan Müşteri", "creditLimit", "100"));
        api.addEntry(id, "DEBT", "90");
        CustomerCardPage card = login().open("Limiti Dolan Müşteri");

        card.writeDebt("10,01", "");
        assertThat(card.errorMessage()).startsWith("Veresiye limiti aşılıyor").contains("kalan: 10,00 ₺");
        assertThat(card.typedAmount()).isEqualTo("10,01");
        assertThat(card.balance()).isEqualTo("90,00 ₺");

        card.takePayment("90,01");
        assertThat(card.errorMessage()).contains("mevcut borçtan fazla olamaz");
        assertThat(card.balance()).isEqualTo("90,00 ₺");
        assertThat(card.entryAmounts()).containsExactly("+90,00 ₺");
    }

    @Test
    @DisplayName("[FR-14][FR-15] hareket yalnızca onay verilirse iptal edilir ve listede kalır")
    void cancelsEntryAfterConfirmation() {
        long id = api.createCustomer(Map.of("fullName", "Yanlış Yazılan Müşteri"));
        api.addEntry(id, "DEBT", "500");
        CustomerCardPage card = login().open("Yanlış Yazılan Müşteri");

        card.startCancellingButGiveUp();
        assertThat(card.balance()).isEqualTo("500,00 ₺");
        assertThat(card.isNewestEntryCancelled()).isFalse();

        card.cancelNewestEntry();
        assertThat(card.successMessage()).isEqualTo("Veresiye iptal edildi: 500,00 ₺");
        assertThat(card.balance()).isEqualTo("0,00 ₺");
        assertThat(card.isNewestEntryCancelled()).isTrue();
        assertThat(card.entryAmounts()).hasSize(1);
    }
}
