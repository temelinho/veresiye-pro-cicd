package com.veresiyepro.web;

import com.veresiyepro.model.Permission;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("AccessRules - hangi adres hangi yetkiyi ister")
class AccessRulesTest {

    @ParameterizedTest(name = "[FR-20] sayfa {0} {1} -> {2}")
    @CsvSource(nullValues = "-", value = {
            "GET,  '',                       -",
            "GET,  /customers/detail,        -",
            "POST, /customers,               CUSTOMER_EDIT",
            "GET,  /customers/edit,          CUSTOMER_EDIT",
            "POST, /customers/delete,        CUSTOMER_DELETE",
            "POST, /customers/entries,       ENTRY_ADD",
            "POST, /customers/entries/cancel, ENTRY_CANCEL",
            "GET,  /customers/reminder,      REMINDER_SEND",
            "POST, /reminder-template,       REMINDER_SEND",
            "GET,  /shop,                    SHOP_EDIT",
            "GET,  /products,                -",
            "POST, /products,                PRODUCT_EDIT",
            "GET,  /products/edit,           PRODUCT_EDIT",
            "GET,  /products/stock,          PRODUCT_EDIT",
            "POST, /categories,              PRODUCT_EDIT",
            "POST, /categories/delete,       PRODUCT_EDIT",
            "GET,  /sales/new,               ENTRY_ADD",
            "GET,  /sales/detail,            -",
            "GET,  /promises,                -",
            "POST, /promises,                ENTRY_ADD",
            "POST, /promises/new,            ENTRY_ADD",
            "GET,  /users,                   USER_MANAGE",
            "POST, /users/edit,              USER_MANAGE",
            "GET,  /audit,                   AUDIT_VIEW",
            "POST, /logout,                  -",
            "POST, /unutulan-yeni-adres,     USER_MANAGE"
    })
    void pages(String method, String path, Permission expected) {
        assertThat(AccessRules.forPage(method, path)).isEqualTo(expected);
    }

    @ParameterizedTest(name = "[FR-20] API {0} {1} -> {2}")
    @CsvSource(nullValues = "-", value = {
            "GET,    /customers,                    -",
            "POST,   /customers,                    CUSTOMER_EDIT",
            "PUT,    /customers/1,                  CUSTOMER_EDIT",
            "DELETE, /customers/1,                  CUSTOMER_DELETE",
            "POST,   /customers/1/entries,          ENTRY_ADD",
            "POST,   /customers/1/entries/2/cancel, ENTRY_CANCEL",
            "GET,    /customers/1/reminder-draft,   REMINDER_SEND",
            "POST,   /customers/1/reminders,        REMINDER_SEND",
            "POST,   /customers/1/sales,            ENTRY_ADD",
            "POST,   /customers/1/promises,         ENTRY_ADD",
            "POST,   /customers/1/yeni,             USER_MANAGE",
            "POST,   /promises/1/close,             ENTRY_ADD",
            "GET,    /products,                     -",
            "PUT,    /products/1,                   PRODUCT_EDIT",
            "POST,   /products/1/stock,             PRODUCT_EDIT",
            "DELETE, /categories/1,                 PRODUCT_EDIT",
            "PUT,    /shop,                         SHOP_EDIT",
            "PUT,    /reminder-template,            REMINDER_SEND",
            "GET,    /me,                           -",
            "GET,    /users,                        USER_MANAGE",
            "GET,    /audit-log,                    AUDIT_VIEW",
            "GET,    /login-log,                    AUDIT_VIEW",
            "POST,   /yeni,                         USER_MANAGE",
            "POST,   -,                             USER_MANAGE"
    })
    void api(String method, String path, Permission expected) {
        assertThat(AccessRules.forApi(method, path)).isEqualTo(expected);
    }
}
