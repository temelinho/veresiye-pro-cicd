package com.veresiyepro.web;

import com.veresiyepro.model.Permission;

import java.util.Set;

/**
 * FR-20: hangi adresin hangi yetkiyi istediği. Listede olmayan değiştirme isteklerini yalnızca kullanıcı
 * yönetebilen rol yapabilir; yeni bir adres eklenip burada unutulursa herkese açık kalmaz.
 */
final class AccessRules {

    static final Set<String> SAFE_METHODS = Set.of("GET", "HEAD", "OPTIONS");

    private AccessRules() {
    }

    /** @return gereken yetki; giriş yapmış olmak yetiyorsa null */
    static Permission forPage(String method, String path) {
        boolean safe = SAFE_METHODS.contains(method);
        return switch (path) {
            case "", "/customers" -> safe ? null : Permission.CUSTOMER_EDIT;
            case "/customers/edit" -> Permission.CUSTOMER_EDIT;
            case "/customers/delete" -> Permission.CUSTOMER_DELETE;
            case "/customers/entries", "/sales/new", "/promises/new" -> Permission.ENTRY_ADD;
            case "/promises" -> safe ? null : Permission.ENTRY_ADD;
            case "/customers/entries/cancel" -> Permission.ENTRY_CANCEL;
            case "/customers/reminder", "/reminder-template" -> Permission.REMINDER_SEND;
            case "/shop" -> Permission.SHOP_EDIT;
            case "/products" -> safe ? null : Permission.PRODUCT_EDIT;
            case "/products/edit", "/products/stock", "/categories", "/categories/delete" -> Permission.PRODUCT_EDIT;
            case "/users", "/users/edit" -> Permission.USER_MANAGE;
            case "/audit" -> Permission.AUDIT_VIEW;
            case "/logout" -> null;
            default -> safe ? null : Permission.USER_MANAGE;
        };
    }

    /** @param pathInfo "/api" sonrası, ör. "/customers/3/entries" */
    static Permission forApi(String method, String pathInfo) {
        String[] p = pathInfo == null ? new String[0] : pathInfo.split("/");
        String resource = p.length > 1 ? p[1] : "";
        String sub = p.length > 3 ? p[3] : "";
        if (resource.equals("users") || resource.equals("roles")) {
            return Permission.USER_MANAGE;
        }
        if (resource.equals("audit-log") || resource.equals("login-log")) {
            return Permission.AUDIT_VIEW;
        }
        if (SAFE_METHODS.contains(method)) {
            return sub.equals("reminder-draft") ? Permission.REMINDER_SEND : null;
        }
        return switch (resource) {
            case "products", "categories" -> Permission.PRODUCT_EDIT;
            case "promises" -> Permission.ENTRY_ADD;
            case "shop" -> Permission.SHOP_EDIT;
            case "reminder-template" -> Permission.REMINDER_SEND;
            case "customers" -> switch (sub) {
                case "" -> method.equals("DELETE") ? Permission.CUSTOMER_DELETE : Permission.CUSTOMER_EDIT;
                case "sales", "promises" -> Permission.ENTRY_ADD;
                case "entries" -> p.length > 4 ? Permission.ENTRY_CANCEL : Permission.ENTRY_ADD;
                case "reminders" -> Permission.REMINDER_SEND;
                default -> Permission.USER_MANAGE;
            };
            default -> Permission.USER_MANAGE;
        };
    }
}
