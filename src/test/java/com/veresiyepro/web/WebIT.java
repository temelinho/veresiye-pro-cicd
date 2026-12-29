package com.veresiyepro.web;

import com.veresiyepro.support.ApiClient;
import com.veresiyepro.support.TestServer;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.net.CookieManager;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpRequest.BodyPublishers;
import java.net.http.HttpResponse;
import java.net.http.HttpResponse.BodyHandlers;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Map;
import java.util.stream.Collectors;

import static org.assertj.core.api.Assertions.assertThat;

/** Tarayıcı gerektirmeyen sayfa davranışları: oturum, yönlendirme, durum kodları ve kaçış. */
@DisplayName("Web sayfaları (gerçek HTTP, Tomcat ve H2)")
class WebIT {

    private HttpClient browser;
    private ApiClient api;

    @BeforeEach
    void newBrowser() {
        browser = HttpClient.newBuilder().cookieHandler(new CookieManager())
                .followRedirects(HttpClient.Redirect.NEVER).build();
        api = new ApiClient(TestServer.baseUrl(), TestServer.USER, TestServer.PASSWORD);
    }

    private HttpResponse<String> send(HttpRequest.Builder request) throws Exception {
        return browser.send(request.timeout(Duration.ofSeconds(60)).build(), BodyHandlers.ofString());
    }

    private static HttpRequest.Builder request(String path) {
        return HttpRequest.newBuilder(URI.create(TestServer.baseUrl() + path));
    }

    private HttpResponse<String> get(String path) throws Exception {
        return send(request(path));
    }

    private static HttpRequest.Builder form(String path, Map<String, String> fields) {
        String body = fields.entrySet().stream()
                .map(e -> e.getKey() + "=" + URLEncoder.encode(e.getValue(), StandardCharsets.UTF_8))
                .collect(Collectors.joining("&"));
        return request(path).header("Content-Type", "application/x-www-form-urlencoded")
                .POST(BodyPublishers.ofString(body));
    }

    private HttpResponse<String> login(String password) throws Exception {
        return send(form("/login", Map.of("username", TestServer.USER, "password", password)));
    }

    private static void assertRedirect(HttpResponse<String> response, String path) {
        assertThat(response.statusCode()).isEqualTo(302);
        assertThat(response.headers().firstValue("Location")).hasValue(path);
    }

    @ParameterizedTest(name = "[FR-16] {0} girişsiz açılmaz")
    @ValueSource(strings = {"/", "/customers", "/customers/detail?id=1", "/customers/edit?id=1",
            "/customers/reminder?id=1", "/shop", "/reminder-template", "/static/..;/customers"})
    void pagesRequireLogin(String path) throws Exception {
        HttpResponse<String> response = get(path);

        // Atlatma denemesini Tomcat kendisi de reddedebilir; önemli olan sayfanın açılmaması
        if (path.contains("..;") && response.statusCode() >= 400) {
            return;
        }
        assertRedirect(response, "/login");
    }

    @Test
    @DisplayName("[FR-16] yanlış parola oturum açmaz")
    void wrongPassword() throws Exception {
        HttpResponse<String> response = login("yanlis");

        assertThat(response.statusCode()).isEqualTo(401);
        assertThat(response.body()).contains("Kullanıcı adı veya parola hatalı.");
        assertRedirect(get("/"), "/login");
    }

    @Test
    @DisplayName("[FR-16] giriş korumalı çerez verir, çıkış oturumu kapatır")
    void loginAndLogout() throws Exception {
        HttpResponse<String> login = login(TestServer.PASSWORD);
        assertRedirect(login, "/");
        assertThat(login.headers().firstValue("Set-Cookie")).hasValueSatisfying(
                cookie -> assertThat(cookie).contains("HttpOnly", "SameSite=Lax"));

        HttpResponse<String> home = get("/");
        assertThat(home.statusCode()).isEqualTo(200);
        assertThat(home.headers().firstValue("Cache-Control")).hasValue("no-store");

        send(form("/logout", Map.of()));
        assertRedirect(get("/"), "/login");
    }

    @Test
    @DisplayName("[FR-16] başka siteden gönderilen form reddedilir")
    void rejectsCrossSitePost() throws Exception {
        login(TestServer.PASSWORD);
        HttpResponse<String> response = send(form("/customers", Map.of("fullName", "Sahte Kayıt"))
                .header("Sec-Fetch-Site", "cross-site"));

        assertThat(response.statusCode()).isEqualTo(403);
        assertThat(api.get("/api/customers?q=Sahte").body()).isEmpty();
    }

    @Test
    @DisplayName("[FR-01] form Türkçe harflerle kaydeder, HTML kodu çalıştırılmadan gösterilir")
    void createsCustomerAndEscapesHtml() throws Exception {
        login(TestServer.PASSWORD);

        assertRedirect(send(form("/customers", Map.of("fullName", "Şükrü <b>Ağır</b>"))), "/");

        assertThat(get("/").body()).contains("Şükrü &lt;b&gt;Ağır&lt;/b&gt;").doesNotContain("<b>Ağır</b>");
        assertThat(api.get("/api/customers?q=%C5%9E%C3%BCkr%C3%BC").body()).hasSize(1);
    }

    @Test
    @DisplayName("[FR-01] hatalı form 400 döner ve yazılanları korur")
    void invalidFormKeepsValues() throws Exception {
        login(TestServer.PASSWORD);

        HttpResponse<String> response = send(form("/customers", Map.of("fullName", "Korunan Ad", "phone", "123")));

        assertThat(response.statusCode()).isEqualTo(400);
        assertThat(response.body()).contains("id=\"form-error\"", "value=\"Korunan Ad\"");
        assertThat(api.get("/api/customers?q=Korunan").body()).isEmpty();
    }

    @ParameterizedTest(name = "yalnızca form gönderimi bekleyen {0} açılırsa ana sayfaya döner")
    @ValueSource(strings = {"/customers/entries", "/customers/entries/cancel", "/customers/delete"})
    void postOnlyPagesRedirectHome(String path) throws Exception {
        login(TestServer.PASSWORD);

        assertRedirect(get(path), "/");
    }

    @ParameterizedTest(name = "{0} -> Türkçe 404 sayfası")
    @ValueSource(strings = {"/yok", "/customers/detail?id=999999", "/customers/edit?id=abc", "/customers/reminder"})
    void turkishNotFoundPage(String path) throws Exception {
        login(TestServer.PASSWORD);

        HttpResponse<String> response = get(path);

        assertThat(response.statusCode()).isEqualTo(404);
        assertThat(response.body()).contains("Sayfa bulunamadı").doesNotContain("Apache Tomcat");
    }

    @Test
    @DisplayName("[FR-19] gönderilemeyecek hatırlatma, nedeniyle birlikte müşteri kartına döner")
    void reminderRefusalIsExplained() throws Exception {
        long id = api.createCustomer(Map.of("fullName", "Borçsuz Web Müşterisi", "email", "a@example.com"));
        login(TestServer.PASSWORD);

        assertRedirect(get("/customers/reminder?id=" + id), "/customers/detail?id=" + id);

        assertThat(get("/customers/detail?id=" + id).body()).contains("Müşterinin borcu yok");
    }
}
