package com.veresiyepro.web;

import com.veresiyepro.App;
import com.veresiyepro.model.Category;
import com.veresiyepro.model.CustomerAccount;
import com.veresiyepro.model.Product;

import java.util.logging.Logger;

/** Canlı demo ortamı için örnek kayıtlar (yalnızca veritabanı boşsa). */
final class DemoData {

    private static final Logger LOG = Logger.getLogger(DemoData.class.getName());

    private DemoData() {
    }

    static void seedIfEmpty(App app) {
        if (!app.customers().listAccounts(null).isEmpty()) {
            return;
        }
        if (app.shop().profile().isEmpty()) {
            app.shop().update("Örnek Market", "Ali Demir", "0555 000 00 00", "ornek.market@example.com");
        }

        CustomerAccount ayse = app.customers().register("Ayşe Yılmaz", "0532 111 22 33", "ayse@example.com", "2000");
        app.ledger().recordDebt(ayse.customer().id(), "450,75", "Haftalık market alışverişi");
        app.ledger().recordPayment(ayse.customer().id(), "200", "Nakit ödeme");

        CustomerAccount mehmet = app.customers().register("Mehmet Öztürk", "0544 222 33 44", "", "");
        app.ledger().recordDebt(mehmet.customer().id(), "1.250,00", "Ay sonu hesabı");

        app.customers().register("Işıl Çelik", "0505 333 44 55", "isil@example.com", "500");

        if (app.products().categories().isEmpty()) {
            Category food = app.products().addCategory("Gıda");
            Category cleaning = app.products().addCategory("Temizlik");
            Product bread = app.products().create("Ekmek", food.id().toString(), "15");
            Product milk = app.products().create("Süt 1 L", food.id().toString(), "42,50");
            Product detergent = app.products().create("Bulaşık Deterjanı", cleaning.id().toString(), "89,90");
            app.sales().moveStock(bread.id(), "IN", "50");
            app.sales().moveStock(milk.id(), "IN", "24");
            app.sales().moveStock(detergent.id(), "IN", "10");
        }
        LOG.info("Demo verileri eklendi");
    }
}
