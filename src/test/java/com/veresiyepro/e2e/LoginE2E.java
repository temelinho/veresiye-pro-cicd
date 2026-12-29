package com.veresiyepro.e2e;

import com.veresiyepro.e2e.pages.CustomerListPage;
import com.veresiyepro.e2e.pages.LoginPage;
import com.veresiyepro.support.TestServer;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("E2E: giriş ve çıkış")
class LoginE2E extends BrowserTest {

    @Test
    @DisplayName("[FR-16] esnaf yanlış paroladan sonra doğrusuyla girer, çıkınca hesaplara ulaşamaz")
    void wrongPasswordThenLoginThenLogout() {
        LoginPage login = new LoginPage(driver);
        assertThat(login.isOpen()).as("adres girişsiz açılınca giriş ekranı gelir").isTrue();

        login.loginExpectingError(TestServer.USER, "yanlis-parola");
        assertThat(login.errorMessage()).isEqualTo("Kullanıcı adı veya parola hatalı.");

        CustomerListPage home = login();
        assertThat(home.isOpen()).isTrue();

        assertThat(home.logout().successMessage()).isEqualTo("Çıkış yapıldı.");
        driver.get(TestServer.baseUrl() + "/customers");
        assertThat(login.isOpen()).as("çıkıştan sonra müşteri listesi açılmaz").isTrue();
    }
}
