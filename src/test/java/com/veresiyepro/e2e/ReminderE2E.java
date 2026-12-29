package com.veresiyepro.e2e;

import com.veresiyepro.e2e.pages.CustomerCardPage;
import com.veresiyepro.e2e.pages.ReminderPage;
import com.veresiyepro.e2e.pages.ShopPage;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("E2E: dükkân bilgileri ve borç hatırlatma")
class ReminderE2E extends BrowserTest {

    @Test
    @DisplayName("[FR-17][FR-19] dükkân sahibi kendi metnini belirler, göndermeden önce değiştirir, aynı gün yineleyemez")
    void ownerWritesAndSendsReminder() {
        long id = api.createCustomer(Map.of("fullName", "Hatırlatılan Müşteri", "email", "musteri@example.com"));
        api.addEntry(id, "DEBT", "320,40");

        ShopPage shop = login().openShop().save("Şen Bakkal", "Ümit Işık");
        assertThat(shop.shopNameInHeader()).isEqualTo("Şen Bakkal");
        shop.saveReminderTemplate("{dükkan} hatırlatması", "Merhaba {müşteri}, borcunuz {borç}. {sahip}");
        assertThat(shop.successMessage()).isEqualTo("Hatırlatma metni kaydedildi.");

        ReminderPage reminder = shop.backHome().open("Hatırlatılan Müşteri").remind();
        assertThat(reminder.subject()).isEqualTo("Şen Bakkal hatırlatması");
        assertThat(reminder.body()).isEqualTo("Merhaba Hatırlatılan Müşteri, borcunuz 320,40 ₺. Ümit Işık");

        CustomerCardPage card = reminder.send("Bu müşteri için elle yazdım.");
        assertThat(card.successMessage()).contains("Deneme modu", "gerçek mail gönderilmedi");
        assertThat(card.lastReminder()).contains("Son hatırlatma");
        assertThat(api.get("/api/customers/" + id + "/reminders").body()).singleElement()
                .satisfies(r -> assertThat(r.path("body").asText()).isEqualTo("Bu müşteri için elle yazdım."));

        assertThat(card.remindExpectingRefusal().flashError()).contains("bugün hatırlatma gönderildi");
    }
}
