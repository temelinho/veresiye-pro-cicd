package com.veresiyepro.web.api;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.veresiyepro.App;
import com.veresiyepro.model.CustomerAccount;
import com.veresiyepro.model.AuditRecord;
import com.veresiyepro.model.Category;
import com.veresiyepro.model.LedgerEntry;
import com.veresiyepro.model.LedgerSummary;
import com.veresiyepro.model.MailMessage;
import com.veresiyepro.model.LoginRecord;
import com.veresiyepro.model.PaymentPromise;
import com.veresiyepro.model.Product;
import com.veresiyepro.model.Reminder;
import com.veresiyepro.model.ReminderTemplate;
import com.veresiyepro.model.Sale;
import com.veresiyepro.model.ShopProfile;
import com.veresiyepro.model.StockMovement;
import com.veresiyepro.model.User;
import com.veresiyepro.service.BusinessRuleException;
import com.veresiyepro.service.MailException;
import com.veresiyepro.service.NotFoundException;
import com.veresiyepro.service.SaleService;
import com.veresiyepro.service.ValidationException;
import com.veresiyepro.web.AppContextListener;
import com.veresiyepro.web.AuthFilter;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * JSON REST API. Uç noktalar docs/api.md dosyasında belgelenmiştir.
 *
 * <pre>
 * GET    /api/customers?q=          müşteriler + bakiyeler
 * POST   /api/customers             yeni müşteri
 * GET    /api/customers/{id}        müşteri hesabı
 * PUT    /api/customers/{id}        müşteri bilgilerini değiştir
 * DELETE /api/customers/{id}        müşteri sil (bakiye 0 ise)
 * GET    /api/customers/{id}/entries  hareket geçmişi
 * POST   /api/customers/{id}/entries  veresiye / tahsilat
 * POST   /api/customers/{id}/entries/{entryId}/cancel  hareketi iptal et
 * GET    /api/customers/{id}/reminder-draft  gönderilecek hatırlatma maili
 * GET    /api/customers/{id}/reminders  gönderilmiş hatırlatmalar
 * POST   /api/customers/{id}/reminders  hatırlatma gönder
 * GET    /api/summary               toplam alacak özeti
 * GET    /api/shop                  dükkân bilgileri
 * PUT    /api/shop                  dükkân bilgilerini değiştir
 * GET    /api/reminder-template     hatırlatma metni
 * PUT    /api/reminder-template     hatırlatma metnini değiştir
 * GET    /api/categories            kategoriler
 * POST   /api/categories            yeni kategori
 * DELETE /api/categories/{id}       boş kategoriyi sil
 * GET    /api/products?q=           ürünler
 * POST   /api/products              yeni ürün
 * GET    /api/products/{id}         ürün
 * PUT    /api/products/{id}         ürünü değiştir
 * GET    /api/products/{id}/stock   stok hareketleri
 * POST   /api/products/{id}/stock   stok girişi veya çıkışı
 * GET    /api/customers/{id}/sales  müşterinin satışları
 * POST   /api/customers/{id}/sales  ürün seçerek veresiye satış
 * GET    /api/sales/{id}            satış
 * GET    /api/promises              açık ödeme sözleri
 * POST   /api/promises/{id}/close   sözü kapat
 * GET    /api/customers/{id}/promises müşterinin ödeme sözleri
 * POST   /api/customers/{id}/promises ödeme sözü al
 * GET    /api/audit-log             son işlemler
 * GET    /api/login-log             son giriş denemeleri
 * GET    /api/me                    giriş yapan kullanıcı ve yetkileri
 * GET    /api/users                 kullanıcılar
 * POST   /api/users                 yeni kullanıcı
 * PUT    /api/users/{id}            kullanıcıyı değiştir
 * </pre>
 */
@WebServlet("/api/*")
public class ApiServlet extends HttpServlet {

    private static final Logger LOG = Logger.getLogger(ApiServlet.class.getName());
    private static final int MAX_NUMBER_DIGITS = 20;
    private static final ObjectMapper MAPPER = new ObjectMapper()
            .registerModule(new JavaTimeModule())
            .enable(DeserializationFeature.USE_BIG_DECIMAL_FOR_FLOATS)
            .disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);

    @Override
    protected void service(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        String path = req.getPathInfo() == null ? "/" : req.getPathInfo();
        try {
            route(req.getMethod(), path.split("/"), req, resp);
        } catch (ValidationException e) {
            error(resp, 400, "VALIDATION_ERROR", e.getMessage(), e.getField());
        } catch (BusinessRuleException e) {
            error(resp, 409, e.getCode(), e.getMessage(), null);
        } catch (NotFoundException e) {
            error(resp, 404, "NOT_FOUND", e.getMessage(), null);
        } catch (MethodNotAllowed e) {
            resp.setHeader("Allow", e.allowed);
            error(resp, 405, e.code, e.getMessage(), null);
        } catch (BadRequest e) {
            error(resp, 400, e.code, e.getMessage(), null);
        } catch (MailException e) {
            LOG.log(Level.WARNING, "Hatırlatma maili gönderilemedi", e);
            error(resp, 502, "MAIL_FAILED", "Mail gönderilemedi, biraz sonra yeniden deneyin", null);
        } catch (RuntimeException e) {
            LOG.log(Level.SEVERE, "Beklenmeyen hata: " + req.getMethod() + " " + req.getRequestURI(), e);
            error(resp, 500, "INTERNAL_ERROR", "Beklenmeyen bir hata oluştu", null);
        }
    }

    private void route(String method, String[] p, HttpServletRequest req, HttpServletResponse resp) throws IOException {
        // p[0] her zaman "" (yol "/" ile başlar)
        if (p.length == 2 && p[1].equals("summary")) {
            requireMethod(method, "GET");
            write(resp, 200, summaryJson(app().ledger().summary()));
            return;
        }
        if (p.length == 2 && p[1].equals("shop")) {
            shop(method, req, resp);
            return;
        }
        if (p.length == 2 && p[1].equals("reminder-template")) {
            reminderTemplate(method, req, resp);
            return;
        }
        if (p.length == 2 && p[1].equals("audit-log")) {
            requireMethod(method, "GET");
            write(resp, 200, app().audit().latestActions().stream().map(ApiServlet::auditJson).toList());
            return;
        }
        if (p.length == 2 && p[1].equals("login-log")) {
            requireMethod(method, "GET");
            write(resp, 200, app().audit().latestLogins().stream().map(ApiServlet::loginJson).toList());
            return;
        }
        if (p.length == 2 && p[1].equals("me")) {
            requireMethod(method, "GET");
            Map<String, Object> me = userJson(currentUser(req));
            me.put("permissions", currentUser(req).role().permissions());
            write(resp, 200, me);
            return;
        }
        if (p.length == 2 && p[1].equals("users")) {
            users(method, req, resp);
            return;
        }
        if (p.length == 3 && p[1].equals("users")) {
            requireMethod(method, "PUT");
            long id = parseId(p[2]);
            JsonNode body = readBody(req);
            write(resp, 200, userJson(app().users().update(currentUser(req), id, text(body, "fullName"),
                    text(body, "role"), flag(body, "active"), text(body, "password"))));
            return;
        }
        if (p.length == 2 && p[1].equals("categories")) {
            categories(method, req, resp);
            return;
        }
        if (p.length == 3 && p[1].equals("categories")) {
            requireMethod(method, "DELETE");
            app().products().deleteCategory(parseId(p[2]));
            resp.setStatus(204);
            return;
        }
        if (p.length == 2 && p[1].equals("products")) {
            products(method, req, resp);
            return;
        }
        if (p.length == 3 && p[1].equals("products")) {
            product(method, parseId(p[2]), req, resp);
            return;
        }
        if (p.length == 4 && p[1].equals("products") && p[3].equals("stock")) {
            stock(method, parseId(p[2]), req, resp);
            return;
        }
        if (p.length == 3 && p[1].equals("sales")) {
            requireMethod(method, "GET");
            write(resp, 200, saleJson(app().sales().get(parseId(p[2]))));
            return;
        }
        if (p.length == 2 && p[1].equals("promises")) {
            requireMethod(method, "GET");
            write(resp, 200, app().promises().listOpen().stream().map(ApiServlet::promiseJson).toList());
            return;
        }
        if (p.length == 4 && p[1].equals("promises") && p[3].equals("close")) {
            requireMethod(method, "POST");
            write(resp, 200, promiseJson(app().promises().close(parseId(p[2]), text(readBody(req), "status"))));
            return;
        }
        if (p.length >= 2 && p[1].equals("customers")) {
            if (p.length == 2) {
                customers(method, req, resp);
                return;
            }
            long id = parseId(p[2]);
            if (p.length == 3) {
                customer(method, id, req, resp);
                return;
            }
            if (p.length == 4 && p[3].equals("entries")) {
                entries(method, id, req, resp);
                return;
            }
            if (p.length == 4 && p[3].equals("sales")) {
                sales(method, id, req, resp);
                return;
            }
            if (p.length == 4 && p[3].equals("promises")) {
                promises(method, id, req, resp);
                return;
            }
            if (p.length == 4 && p[3].equals("reminder-draft")) {
                requireMethod(method, "GET");
                write(resp, 200, draftJson(app().reminders().draft(id)));
                return;
            }
            if (p.length == 4 && p[3].equals("reminders")) {
                reminders(method, id, req, resp);
                return;
            }
            if (p.length == 6 && p[3].equals("entries") && p[5].equals("cancel")) {
                requireMethod(method, "POST");
                write(resp, 200, entryResult(app().ledger().cancel(id, parseId(p[4]))));
                return;
            }
        }
        error(resp, 404, "NOT_FOUND", "Böyle bir API uç noktası yok: " + req.getPathInfo(), null);
    }

    private void shop(String method, HttpServletRequest req, HttpServletResponse resp) throws IOException {
        if (method.equals("GET")) {
            // Bilgiler henüz girilmemişse bütün alanlar null döner
            write(resp, 200, shopJson(app().shop().profile().orElse(new ShopProfile(null, null, null, null))));
        } else if (method.equals("PUT")) {
            JsonNode body = readBody(req);
            write(resp, 200, shopJson(app().shop().update(text(body, "shopName"), text(body, "ownerName"),
                    text(body, "phone"), text(body, "email"))));
        } else {
            throw new MethodNotAllowed("GET, PUT");
        }
    }

    private void users(String method, HttpServletRequest req, HttpServletResponse resp) throws IOException {
        if (method.equals("GET")) {
            write(resp, 200, app().users().list().stream().map(ApiServlet::userJson).toList());
        } else if (method.equals("POST")) {
            JsonNode body = readBody(req);
            write(resp, 201, userJson(app().users().create(text(body, "username"), text(body, "fullName"),
                    text(body, "password"), text(body, "role"))));
        } else {
            throw new MethodNotAllowed("GET, POST");
        }
    }

    private void categories(String method, HttpServletRequest req, HttpServletResponse resp) throws IOException {
        if (method.equals("GET")) {
            write(resp, 200, app().products().categories().stream().map(ApiServlet::categoryJson).toList());
        } else if (method.equals("POST")) {
            write(resp, 201, categoryJson(app().products().addCategory(text(readBody(req), "name"))));
        } else {
            throw new MethodNotAllowed("GET, POST");
        }
    }

    private void products(String method, HttpServletRequest req, HttpServletResponse resp) throws IOException {
        if (method.equals("GET")) {
            write(resp, 200, app().products().list(req.getParameter("q")).stream()
                    .map(ApiServlet::productJson).toList());
        } else if (method.equals("POST")) {
            JsonNode body = readBody(req);
            write(resp, 201, productJson(app().products().create(text(body, "name"), text(body, "categoryId"),
                    text(body, "price"))));
        } else {
            throw new MethodNotAllowed("GET, POST");
        }
    }

    private void product(String method, long id, HttpServletRequest req, HttpServletResponse resp) throws IOException {
        if (method.equals("GET")) {
            write(resp, 200, productJson(app().products().get(id)));
        } else if (method.equals("PUT")) {
            JsonNode body = readBody(req);
            write(resp, 200, productJson(app().products().update(id, text(body, "name"), text(body, "categoryId"),
                    text(body, "price"), flag(body, "active"))));
        } else {
            throw new MethodNotAllowed("GET, PUT");
        }
    }

    private void stock(String method, long id, HttpServletRequest req, HttpServletResponse resp) throws IOException {
        if (method.equals("GET")) {
            write(resp, 200, app().sales().movements(id).stream().map(ApiServlet::movementJson).toList());
        } else if (method.equals("POST")) {
            JsonNode body = readBody(req);
            write(resp, 201, productJson(app().sales().moveStock(id, text(body, "type"), text(body, "quantity"))));
        } else {
            throw new MethodNotAllowed("GET, POST");
        }
    }

    private void sales(String method, long id, HttpServletRequest req, HttpServletResponse resp) throws IOException {
        if (method.equals("GET")) {
            write(resp, 200, app().sales().history(id).stream().map(ApiServlet::saleJson).toList());
        } else if (method.equals("POST")) {
            write(resp, 201, saleJson(app().sales().sell(currentUser(req), id, saleLines(readBody(req)))));
        } else {
            throw new MethodNotAllowed("GET, POST");
        }
    }

    private void promises(String method, long id, HttpServletRequest req, HttpServletResponse resp) throws IOException {
        if (method.equals("GET")) {
            write(resp, 200, app().promises().history(id).stream().map(ApiServlet::promiseJson).toList());
        } else if (method.equals("POST")) {
            JsonNode body = readBody(req);
            write(resp, 201, promiseJson(app().promises().promise(id, text(body, "dueDate"), text(body, "amount"))));
        } else {
            throw new MethodNotAllowed("GET, POST");
        }
    }

    private static List<SaleService.Line> saleLines(JsonNode body) {
        JsonNode items = body.get("items");
        if (items == null || !items.isArray()) {
            throw new ValidationException("items", "items alanı ürün satırlarından oluşan bir dizi olmalı");
        }
        List<SaleService.Line> lines = new ArrayList<>();
        for (JsonNode item : items) {
            lines.add(new SaleService.Line(text(item, "productId"), text(item, "quantity")));
        }
        return lines;
    }

    private void customers(String method, HttpServletRequest req, HttpServletResponse resp) throws IOException {
        if (method.equals("GET")) {
            List<Map<String, Object>> list = app().customers().listAccounts(req.getParameter("q")).stream()
                    .map(ApiServlet::accountJson).toList();
            write(resp, 200, list);
        } else if (method.equals("POST")) {
            JsonNode body = readBody(req);
            CustomerAccount created = app().customers().register(
                    text(body, "fullName"), text(body, "phone"), text(body, "email"),
                    text(body, "creditLimit"));
            resp.setHeader("Location", req.getContextPath() + "/api/customers/" + created.customer().id());
            write(resp, 201, accountJson(created));
        } else {
            throw new MethodNotAllowed("GET, POST");
        }
    }

    private void customer(String method, long id, HttpServletRequest req, HttpServletResponse resp) throws IOException {
        if (method.equals("GET")) {
            write(resp, 200, accountJson(app().customers().getAccount(id)));
        } else if (method.equals("PUT")) {
            JsonNode body = readBody(req);
            write(resp, 200, accountJson(app().customers().update(id,
                    text(body, "fullName"), text(body, "phone"), text(body, "email"),
                    text(body, "creditLimit"))));
        } else if (method.equals("DELETE")) {
            app().customers().delete(id);
            resp.setStatus(204);
        } else {
            throw new MethodNotAllowed("GET, PUT, DELETE");
        }
    }

    private void entries(String method, long id, HttpServletRequest req, HttpServletResponse resp) throws IOException {
        if (method.equals("GET")) {
            write(resp, 200, app().ledger().history(id).stream().map(ApiServlet::entryJson).toList());
        } else if (method.equals("POST")) {
            JsonNode body = readBody(req);
            LedgerEntry entry = app().ledger().record(id, text(body, "type"), text(body, "amount"),
                    text(body, "description"));
            write(resp, 201, entryResult(entry));
        } else {
            throw new MethodNotAllowed("GET, POST");
        }
    }

    private void reminderTemplate(String method, HttpServletRequest req, HttpServletResponse resp) throws IOException {
        if (method.equals("GET")) {
            write(resp, 200, templateJson(app().reminders().template()));
        } else if (method.equals("PUT")) {
            JsonNode body = readBody(req);
            write(resp, 200, templateJson(app().reminders().updateTemplate(text(body, "subject"), text(body, "body"))));
        } else {
            throw new MethodNotAllowed("GET, PUT");
        }
    }

    private void reminders(String method, long id, HttpServletRequest req, HttpServletResponse resp) throws IOException {
        if (method.equals("GET")) {
            write(resp, 200, app().reminders().history(id).stream().map(ApiServlet::reminderJson).toList());
        } else if (method.equals("POST")) {
            JsonNode body = readBody(req);
            write(resp, 201, reminderJson(app().reminders().send(id, text(body, "subject"), text(body, "body"))));
        } else {
            throw new MethodNotAllowed("GET, POST");
        }
    }

    // ---- JSON dönüşümleri ----

    /** Hareket ve işlem sonrası güncel bakiye. */
    private Map<String, Object> entryResult(LedgerEntry entry) {
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("entry", entryJson(entry));
        result.put("balance", app().ledger().balanceOf(entry.customerId()));
        return result;
    }

    static Map<String, Object> accountJson(CustomerAccount a) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", a.customer().id());
        m.put("fullName", a.customer().fullName());
        m.put("phone", a.customer().phone());
        m.put("email", a.customer().email());
        m.put("creditLimit", a.customer().creditLimit());
        m.put("balance", a.balance());
        m.put("remainingLimit", a.getRemainingLimit());
        m.put("createdAt", a.customer().createdAt());
        return m;
    }

    /** Parola özeti bilerek yazılmaz. */
    static Map<String, Object> userJson(User u) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", u.id());
        m.put("username", u.username());
        m.put("fullName", u.fullName());
        m.put("role", u.role().code());
        m.put("active", u.active());
        m.put("createdAt", u.createdAt());
        return m;
    }

    static Map<String, Object> categoryJson(Category c) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", c.id());
        m.put("name", c.name());
        return m;
    }

    static Map<String, Object> productJson(Product p) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", p.id());
        m.put("name", p.name());
        m.put("category", categoryJson(p.category()));
        m.put("price", p.price());
        m.put("stock", p.stock());
        m.put("active", p.active());
        return m;
    }

    static Map<String, Object> auditJson(AuditRecord a) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", a.id());
        m.put("username", a.username());
        m.put("action", a.action().name());
        m.put("request", a.request());
        m.put("detail", a.detail());
        m.put("createdAt", a.createdAt());
        return m;
    }

    static Map<String, Object> loginJson(LoginRecord l) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", l.id());
        m.put("username", l.username());
        m.put("api", l.api());
        m.put("success", l.success());
        m.put("createdAt", l.createdAt());
        return m;
    }

    static Map<String, Object> promiseJson(PaymentPromise p) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", p.id());
        m.put("customerId", p.customerId());
        m.put("customerName", p.customerName());
        m.put("dueDate", p.dueDate());
        m.put("amount", p.amount());
        m.put("status", p.status().name());
        m.put("overdue", p.overdue());
        m.put("createdAt", p.createdAt());
        return m;
    }

    static Map<String, Object> movementJson(StockMovement s) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", s.id());
        m.put("type", s.type().name());
        m.put("quantity", s.quantity());
        m.put("createdAt", s.createdAt());
        return m;
    }

    static Map<String, Object> saleJson(Sale s) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", s.id());
        m.put("customerId", s.customerId());
        m.put("entryId", s.entryId());
        m.put("soldBy", s.soldBy());
        m.put("createdAt", s.createdAt());
        m.put("cancelled", s.cancelled());
        m.put("total", s.total());
        m.put("items", s.items().stream().map(i -> {
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("productId", i.productId());
            item.put("productName", i.productName());
            item.put("quantity", i.quantity());
            item.put("unitPrice", i.unitPrice());
            return item;
        }).toList());
        return m;
    }

    static Map<String, Object> entryJson(LedgerEntry e) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", e.id());
        m.put("customerId", e.customerId());
        m.put("type", e.type().name());
        m.put("amount", e.amount());
        m.put("description", e.description());
        m.put("createdAt", e.createdAt());
        m.put("cancelledAt", e.cancelledAt());
        return m;
    }

    static Map<String, Object> summaryJson(LedgerSummary s) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("totalReceivable", s.totalReceivable());
        m.put("debtorCount", s.debtorCount());
        m.put("customerCount", s.customerCount());
        return m;
    }

    static Map<String, Object> shopJson(ShopProfile p) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("shopName", p.shopName());
        m.put("ownerName", p.ownerName());
        m.put("phone", p.phone());
        m.put("email", p.email());
        return m;
    }

    static Map<String, Object> templateJson(ReminderTemplate t) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("subject", t.subject());
        m.put("body", t.body());
        return m;
    }

    static Map<String, Object> draftJson(MailMessage d) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("to", d.to());
        m.put("subject", d.subject());
        m.put("body", d.body());
        return m;
    }

    static Map<String, Object> reminderJson(Reminder r) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", r.id());
        m.put("customerId", r.customerId());
        m.put("email", r.email());
        m.put("subject", r.subject());
        m.put("body", r.body());
        m.put("sentAt", r.sentAt());
        m.put("simulated", r.simulated());
        return m;
    }

    // ---- yardımcılar ----

    private App app() {
        return (App) getServletContext().getAttribute(AppContextListener.APP_ATTRIBUTE);
    }

    private static User currentUser(HttpServletRequest req) {
        return (User) req.getAttribute(AuthFilter.CURRENT_USER);
    }

    private static JsonNode readBody(HttpServletRequest req) throws IOException {
        try {
            JsonNode node = MAPPER.readTree(req.getInputStream());
            if (node == null || !node.isObject()) {
                throw new BadRequest("INVALID_JSON", "İstek gövdesi bir JSON nesnesi olmalı");
            }
            return node;
        } catch (JsonProcessingException | NumberFormatException e) {
            // NumberFormatException: Jackson, üssü aşırı büyük sayılarda (1e99999999999) bunu fırlatıyor
            throw new BadRequest("INVALID_JSON", "İstek gövdesi geçerli bir JSON değil");
        }
    }

    /** Alanı metin olarak okur; sayı gelirse Türkçe yazıma çevirir, yoksa null döner. */
    private static String text(JsonNode body, String field) {
        JsonNode v = body.get(field);
        if (v == null || v.isNull()) {
            return null;
        }
        if (v.isTextual()) {
            return v.textValue();
        }
        if (v.isNumber()) {
            return numberText(v.decimalValue(), field);
        }
        throw new ValidationException(field, field + " alanı metin veya sayı olmalı");
    }

    private static boolean flag(JsonNode body, String field) {
        JsonNode v = body.get(field);
        if (v == null || !v.isBoolean()) {
            throw new ValidationException(field, field + " alanı true veya false olmalı");
        }
        return v.booleanValue();
    }

    /**
     * JSON sayısında nokta her zaman ondalık ayraçtır. Virgüle çevrilmezse 1.125 sayısı,
     * metin olarak yazılan "1.125" gibi binlik ayraçlı (1125) sanılırdı.
     */
    private static String numberText(BigDecimal number, String field) {
        boolean tooLarge = (long) number.precision() - number.scale() > MAX_NUMBER_DIGITS;
        if (tooLarge || number.scale() > MAX_NUMBER_DIGITS) {
            throw new ValidationException(field, field + " alanındaki sayı desteklenen aralığın dışında");
        }
        return number.toPlainString().replace('.', ',');
    }

    private static long parseId(String raw) {
        try {
            long id = Long.parseLong(raw);
            if (id > 0) {
                return id;
            }
        } catch (NumberFormatException ignored) {
            // aşağıda
        }
        throw new BadRequest("INVALID_ID", "Geçersiz kayıt numarası: " + raw);
    }

    private static void requireMethod(String method, String allowed) {
        if (!method.equals(allowed)) {
            throw new MethodNotAllowed(allowed);
        }
    }

    private static void write(HttpServletResponse resp, int status, Object body) throws IOException {
        resp.setStatus(status);
        resp.setContentType("application/json;charset=UTF-8");
        MAPPER.writeValue(resp.getOutputStream(), body);
    }

    private static void error(HttpServletResponse resp, int status, String code, String message, String field)
            throws IOException {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("error", code);
        body.put("message", message);
        if (field != null) {
            body.put("field", field);
        }
        write(resp, status, body);
    }

    private static class BadRequest extends RuntimeException {
        final String code;

        BadRequest(String code, String message) {
            super(message);
            this.code = code;
        }
    }

    private static class MethodNotAllowed extends BadRequest {
        final String allowed;

        MethodNotAllowed(String allowed) {
            super("METHOD_NOT_ALLOWED", "Bu uç nokta için izin verilen metotlar: " + allowed);
            this.allowed = allowed;
        }
    }
}
