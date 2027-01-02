package com.veresiyepro.model;

/** Rollere verilen yetkiler. Hangi rolün hangisine sahip olduğu role_permission tablosundadır. */
public enum Permission {
    CUSTOMER_EDIT("Müşteri ekleme, düzenleme"),
    CUSTOMER_DELETE("Müşteri silme"),
    ENTRY_ADD("Veresiye, tahsilat, satış, söz"),
    ENTRY_CANCEL("Hareket iptali"),
    /** Borç hatırlatma ve hatırlatma metni. */
    REMINDER_SEND("Borç hatırlatma"),
    SHOP_EDIT("Dükkân bilgileri"),
    /** Ürün, kategori ve stok. */
    PRODUCT_EDIT("Ürün ve stok"),
    USER_MANAGE("Kullanıcı yönetimi"),
    /** İşlem ve giriş kayıtlarını görme. */
    AUDIT_VIEW("Kayıtları görme");

    private final String label;

    Permission(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
