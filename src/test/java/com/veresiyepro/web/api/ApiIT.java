package com.veresiyepro.web.api;

import com.veresiyepro.support.ApiClient;
import com.veresiyepro.support.ApiClient.Response;
import com.veresiyepro.support.TestServer;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("REST API (gerçek HTTP, Tomcat ve H2)")
class ApiIT {

    private static ApiClient api;

    @BeforeAll
    static void startServer() {
        api = new ApiClient(TestServer.baseUrl(), TestServer.USER, TestServer.PASSWORD);
    }

    private static void assertError(Response response, int status, String code) {
        assertThat(response.status()).as("%s", response.body()).isEqualTo(status);
        assertThat(response.text("error")).isEqualTo(code);
        assertThat(response.text("message")).isNotBlank();
    }

    private static void assertInvalidField(Response response, String field) {
        assertError(response, 400, "VALIDATION_ERROR");
        assertThat(response.text("field")).isEqualTo(field);
    }

    private static long debtor(String name, String debt) {
        long id = api.createCustomer(Map.of("fullName", name, "email", "musteri@example.com"));
        api.addEntry(id, "DEBT", debt);
        return id;
    }

    // ---- kimlik doğrulama ve genel davranış ----

    @ParameterizedTest(name = "[FR-16] {0} parolasız açılmaz")
    @ValueSource(strings = {"/api/customers", "/api/summary", "/api/shop", "/api/reminder-template"})
    void requiresAuthentication(String path) {
        Response response = new ApiClient(TestServer.baseUrl(), null, null).get(path);

        assertError(response, 401, "UNAUTHORIZED");
        assertThat(response.raw().headers().firstValue("WWW-Authenticate")).hasValueSatisfying(
                value -> assertThat(value).startsWith("Basic"));
    }

    @Test
    @DisplayName("[FR-16] yanlış parola reddedilir ve kayıt oluşmaz")
    void rejectsWrongPassword() {
        Response response = new ApiClient(TestServer.baseUrl(), TestServer.USER, "yanlis")
                .post("/api/customers", Map.of("fullName", "Yetkisiz Kayıt"));

        assertError(response, 401, "UNAUTHORIZED");
        assertThat(api.get("/api/customers?q=Yetkisiz").body()).isEmpty();
    }

    @Test
    @DisplayName("[FR-11] /health parolasız açılır, uygulama ve veritabanı durumunu döner")
    void health() {
        Response response = new ApiClient(TestServer.baseUrl(), null, null).get("/health");

        assertThat(response.status()).isEqualTo(200);
        assertThat(response.text("status")).isEqualTo("UP");
        assertThat(response.text("database")).isEqualTo("UP");
        assertThat(response.text("version")).isNotBlank();
    }

    @ParameterizedTest(name = "{0} {1} -> 405, izin verilen: {2}")
    @CsvSource({
            "DELETE, /api/customers,                  'GET, POST'",
            "POST,   /api/customers/1,                'GET, PUT, DELETE'",
            "PUT,    /api/customers/1/entries,        'GET, POST'",
            "GET,    /api/customers/1/entries/1/cancel, POST",
            "POST,   /api/customers/1/reminder-draft, GET",
            "DELETE, /api/customers/1/reminders,      'GET, POST'",
            "POST,   /api/summary,                    GET",
            "POST,   /api/shop,                       'GET, PUT'",
            "DELETE, /api/reminder-template,          'GET, PUT'"
    })
    void methodNotAllowed(String method, String path, String allowed) {
        Response response = api.send(method, path, null);

        assertError(response, 405, "METHOD_NOT_ALLOWED");
        assertThat(response.raw().headers().firstValue("Allow")).hasValue(allowed);
    }

    @ParameterizedTest(name = "{0} {1} -> 404")
    @CsvSource({
            "GET,    /api/yok",
            "GET,    /api/customers/999999",
            "DELETE, /api/customers/999999",
            "GET,    /api/customers/999999/entries",
            "POST,   /api/customers/999999/entries/1/cancel",
            "GET,    /api/customers/999999/reminder-draft",
            "GET,    /api/customers/999999/reminders"
    })
    void notFound(String method, String path) {
        assertError(api.send(method, path, null), 404, "NOT_FOUND");
    }

    @ParameterizedTest(name = "geçersiz kayıt numarası: {0}")
    @ValueSource(strings = {"abc", "0", "-1", "99999999999999999999"})
    void invalidId(String id) {
        assertError(api.get("/api/customers/" + id), 400, "INVALID_ID");
    }

    @ParameterizedTest(name = "bozuk gövde: {0}")
    @ValueSource(strings = {"{", "[]", "\"metin\"", "", "{\"creditLimit\": 1e99999999999}"})
    void invalidJson(String body) {
        assertError(api.send("POST", "/api/customers", body), 400, "INVALID_JSON");
    }

    // ---- müşteriler ----

    @Test
    @DisplayName("[FR-01][FR-18] müşteri eklenir, Türkçe harfler ve düzene sokulan alanlar geri okunur")
    void createsCustomer() {
        Response created = api.post("/api/customers", Map.of("fullName", "  Işıl   Çağrı Öğüş ",
                "phone", "+90 532 000 00 01", "email", "ISIL@Example.com", "creditLimit", "1.250,50"));

        assertThat(created.status()).isEqualTo(201);
        assertThat(created.raw().headers().firstValue("Content-Type")).hasValue("application/json;charset=UTF-8");
        String location = created.raw().headers().firstValue("Location").orElseThrow();
        Response read = api.get(location);
        assertThat(read.body()).isEqualTo(created.body());
        assertThat(read.text("fullName")).isEqualTo("Işıl Çağrı Öğüş");
        assertThat(read.text("phone")).isEqualTo("05320000001");
        assertThat(read.text("email")).isEqualTo("isil@example.com");
        assertThat(read.number("creditLimit")).isEqualByComparingTo("1250.50");
        assertThat(read.number("balance")).isEqualByComparingTo("0");
    }

    @Test
    @DisplayName("[FR-01][FR-18] geçersiz alanlar alan adıyla birlikte 400 döner")
    void rejectsInvalidCustomer() {
        assertInvalidField(api.post("/api/customers", Map.of()), "fullName");
        assertInvalidField(api.post("/api/customers", Map.of("fullName", "Ali Veli", "phone", "123")), "phone");
        assertInvalidField(api.post("/api/customers", Map.of("fullName", "Ali Veli", "email", "ali@")), "email");
        assertInvalidField(api.post("/api/customers", Map.of("fullName", "Ali Veli", "creditLimit", "-1")),
                "creditLimit");
        assertInvalidField(api.post("/api/customers", Map.of("fullName", true)), "fullName");
    }

    @Test
    @DisplayName("[FR-02] aynı telefonla ikinci müşteri 409 döner")
    void rejectsDuplicatePhone() {
        api.createCustomer(Map.of("fullName", "İlk Müşteri", "phone", "05320000002"));

        assertError(api.post("/api/customers", Map.of("fullName", "İkinci Müşteri", "phone", "0532 000 00 02")),
                409, "DUPLICATE_PHONE");
    }

    @Test
    @DisplayName("[FR-03] arama Türkçe harflere duyarlı biçimde URL üzerinden çalışır")
    void searchesCustomers() {
        long id = api.createCustomer(Map.of("fullName", "IŞIKLI Kırtasiye"));

        Response found = api.get("/api/customers?q=%C4%B1%C5%9F%C4%B1kl%C4%B1");   // ışıklı

        assertThat(found.status()).isEqualTo(200);
        assertThat(found.body()).singleElement().satisfies(c -> assertThat(c.path("id").asLong()).isEqualTo(id));
    }

    @Test
    @DisplayName("[FR-13] güncellemede gönderilmeyen alanlar silinir, hatalı güncelleme kaydı değiştirmez")
    void updatesCustomer() {
        long id = api.createCustomer(Map.of("fullName", "Eski Ad", "phone", "05320000003", "creditLimit", "100"));

        Response updated = api.put("/api/customers/" + id, Map.of("fullName", "Yeni Ad"));

        assertThat(updated.status()).isEqualTo(200);
        assertThat(updated.text("fullName")).isEqualTo("Yeni Ad");
        assertThat(updated.text("phone")).isNull();
        assertThat(updated.number("creditLimit")).isEqualByComparingTo("0");
        assertInvalidField(api.put("/api/customers/" + id, Map.of("fullName", " ")), "fullName");
        assertThat(api.get("/api/customers/" + id).text("fullName")).isEqualTo("Yeni Ad");
    }

    @Test
    @DisplayName("[FR-08] borçlu müşteri silinemez, borcu kapanınca silinir")
    void deletesOnlySettledCustomer() {
        long id = debtor("Silinecek Müşteri", "50");
        assertError(api.delete("/api/customers/" + id), 409, "BALANCE_NOT_ZERO");

        api.addEntry(id, "PAYMENT", "50");

        assertThat(api.delete("/api/customers/" + id).status()).isEqualTo(204);
        assertThat(api.get("/api/customers/" + id).status()).isEqualTo(404);
    }

    // ---- hareketler ----

    @Test
    @DisplayName("[FR-04][FR-05][FR-09] hareketler kaydedilir, bakiye döner, geçmiş yeniden eskiye listelenir")
    void recordsEntries() {
        long id = api.createCustomer(Map.of("fullName", "Hareketli Müşteri"));
        String path = "/api/customers/" + id + "/entries";

        Response debt = api.post(path, Map.of("type", "DEBT", "amount", "1.250,50", "description", "Çay, şeker"));
        Response payment = api.post(path, Map.of("type", "PAYMENT", "amount", "250,50"));

        assertThat(debt.status()).isEqualTo(201);
        assertThat(debt.number("balance")).isEqualByComparingTo("1250.50");
        assertThat(payment.number("balance")).isEqualByComparingTo("1000");
        assertThat(api.get(path).body()).extracting(e -> e.path("type").asText()).containsExactly("PAYMENT", "DEBT");
        assertThat(api.get(path).body().get(1).path("description").asText()).isEqualTo("Çay, şeker");
    }

    @Test
    @DisplayName("[FR-04][FR-05][FR-07] kural dışı hareketler reddedilir, bakiye değişmez")
    void rejectsInvalidEntries() {
        long id = api.createCustomer(Map.of("fullName", "Limitli Müşteri", "creditLimit", "100"));
        String path = "/api/customers/" + id + "/entries";
        assertError(api.post(path, Map.of("type", "PAYMENT", "amount", "1")), 409, "NO_DEBT");
        api.addEntry(id, "DEBT", "100");

        assertInvalidField(api.post(path, Map.of("type", "HEDIYE", "amount", "1")), "type");
        assertInvalidField(api.post(path, Map.of("type", "DEBT", "amount", "0")), "amount");
        assertError(api.post(path, Map.of("type", "DEBT", "amount", "0,01")), 409, "CREDIT_LIMIT_EXCEEDED");
        assertError(api.post(path, Map.of("type", "PAYMENT", "amount", "100,01")), 409, "PAYMENT_EXCEEDS_DEBT");
        assertThat(api.get("/api/customers/" + id).number("balance")).isEqualByComparingTo("100");
    }

    @Test
    @DisplayName("[FR-12] JSON sayısında nokta ondalık, metinde binlik ayraçtır")
    void numberAndTextAmounts() {
        long id = api.createCustomer(Map.of("fullName", "Tutar Denemesi"));
        String path = "/api/customers/" + id + "/entries";

        // 1.125 sayısı 1125 sanılmamalı: üç ondalıklı olduğu için reddedilir
        assertInvalidField(api.send("POST", path, "{\"type\":\"DEBT\",\"amount\":1.125}"), "amount");
        assertInvalidField(api.send("POST", path, "{\"type\":\"DEBT\",\"amount\":1e30}"), "amount");
        assertThat(api.send("POST", path, "{\"type\":\"DEBT\",\"amount\":1.5}").number("balance"))
                .isEqualByComparingTo("1.5");
        assertThat(api.send("POST", path, "{\"type\":\"DEBT\",\"amount\":\"1.125\"}").number("balance"))
                .isEqualByComparingTo("1126.5");
    }

    @Test
    @DisplayName("[FR-14] hareket iptal edilir, ikinci iptal ve başka müşterinin hareketi reddedilir")
    void cancelsEntry() {
        long id = api.createCustomer(Map.of("fullName", "İptal Denemesi"));
        long other = api.createCustomer(Map.of("fullName", "Başka Müşteri"));
        long entry = api.addEntry(id, "DEBT", "75");
        String cancel = "/entries/" + entry + "/cancel";

        assertError(api.post("/api/customers/" + other + cancel, Map.of()), 404, "NOT_FOUND");
        Response cancelled = api.post("/api/customers/" + id + cancel, Map.of());

        assertThat(cancelled.status()).isEqualTo(200);
        assertThat(cancelled.number("balance")).isEqualByComparingTo("0");
        assertThat(cancelled.body().path("entry").path("cancelledAt").asText()).isNotBlank();
        assertError(api.post("/api/customers/" + id + cancel, Map.of()), 409, "ALREADY_CANCELLED");
    }

    @Test
    @DisplayName("[FR-10] özet, eklenen borç kadar artar")
    void summary() {
        Response before = api.get("/api/summary");

        debtor("Özet Müşterisi", "123,45");

        Response after = api.get("/api/summary");
        assertThat(after.status()).isEqualTo(200);
        assertThat(after.number("totalReceivable").subtract(before.number("totalReceivable")))
                .isEqualByComparingTo("123.45");
        assertThat(after.body().path("debtorCount").asInt()).isEqualTo(before.body().path("debtorCount").asInt() + 1);
        assertThat(after.body().path("customerCount").asInt())
                .isEqualTo(before.body().path("customerCount").asInt() + 1);
    }

    // ---- dükkân ve hatırlatma ----

    @Test
    @DisplayName("[FR-17] dükkân bilgileri kaydedilir, geçersizi reddedilir")
    void shop() {
        Map<String, String> shop = Map.of("shopName", "Örnek Market", "ownerName", "Ali Demir",
                "phone", "05550000000", "email", "market@example.com");

        assertThat(api.put("/api/shop", shop).status()).isEqualTo(200);
        assertInvalidField(api.put("/api/shop", Map.of("shopName", "X")), "ownerName");

        Response read = api.get("/api/shop");
        shop.forEach((field, value) -> assertThat(read.text(field)).isEqualTo(value));
    }

    @Test
    @DisplayName("[FR-19] hatırlatma metni değiştirilir, bilinmeyen alan reddedilir")
    void reminderTemplate() {
        Map<String, String> template = Map.of("subject", "{dükkan}", "body", "Sayın {müşteri}\nborç: {borç}");

        assertThat(api.put("/api/reminder-template", template).status()).isEqualTo(200);
        assertInvalidField(api.put("/api/reminder-template", Map.of("subject", "x", "body", "{tutar}")), "body");

        assertThat(api.get("/api/reminder-template").text("body")).isEqualTo("Sayın {müşteri}\nborç: {borç}");
    }

    @Test
    @DisplayName("[FR-19] taslak gösterilir, onaylanan metin gönderilir, aynı gün ikincisi reddedilir")
    void sendsReminder() {
        api.put("/api/shop", Map.of("shopName", "Örnek Market", "ownerName", "Ali Demir"));
        long id = debtor("Hatırlatılacak Müşteri", "250,75");
        String path = "/api/customers/" + id;

        Response draft = api.get(path + "/reminder-draft");
        assertThat(draft.status()).isEqualTo(200);
        assertThat(draft.text("to")).isEqualTo("musteri@example.com");
        assertThat(draft.text("body")).contains("Hatırlatılacak Müşteri", "250,75 ₺");
        assertThat(api.get(path + "/reminders").body()).isEmpty();

        Map<String, String> message = Map.of("subject", "Borcunuz", "body", "Elle yazılan metin");
        Response sent = api.post(path + "/reminders", message);
        assertThat(sent.status()).isEqualTo(201);
        assertThat(sent.body().path("simulated").asBoolean()).isTrue();
        assertThat(api.get(path + "/reminders").body()).singleElement()
                .satisfies(r -> assertThat(r.path("body").asText()).isEqualTo("Elle yazılan metin"));
        assertError(api.post(path + "/reminders", message), 409, "ALREADY_SENT_TODAY");
    }

    @Test
    @DisplayName("[FR-19] borcu veya e-postası olmayana ve boş metinle hatırlatma gönderilmez")
    void rejectsReminder() {
        Map<String, String> message = Map.of("subject", "Konu", "body", "Metin");
        long noDebt = api.createCustomer(Map.of("fullName", "Borçsuz Müşteri", "email", "a@example.com"));
        long noEmail = api.createCustomer(Map.of("fullName", "Adressiz Müşteri"));
        api.addEntry(noEmail, "DEBT", "10");
        long debtor = debtor("Borçlu Müşteri", "10");

        assertError(api.post("/api/customers/" + noDebt + "/reminders", message), 409, "NO_DEBT");
        assertError(api.post("/api/customers/" + noEmail + "/reminders", message), 409, "NO_EMAIL");
        assertInvalidField(api.post("/api/customers/" + debtor + "/reminders", Map.of("subject", "Konu")), "body");
        assertThat(api.get("/api/customers/" + debtor + "/reminders").body()).isEmpty();
    }
}
