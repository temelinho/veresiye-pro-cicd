package com.veresiyepro.model;

/** Rollere verilen yetkiler. Hangi rolün hangisine sahip olduğu role_permission tablosundadır. */
public enum Permission {
    /** Müşteri ekleme ve düzenleme. */
    CUSTOMER_EDIT,
    CUSTOMER_DELETE,
    /** Veresiye ve tahsilat girme. */
    ENTRY_ADD,
    ENTRY_CANCEL,
    /** Borç hatırlatma ve hatırlatma metni. */
    REMINDER_SEND,
    SHOP_EDIT,
    /** Ürün ve kategori ekleme, değiştirme. */
    PRODUCT_EDIT,
    USER_MANAGE
}
