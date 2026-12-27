package com.veresiyepro.web;

import com.veresiyepro.App;
import com.veresiyepro.model.CustomerAccount;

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
        LOG.info("Demo verileri eklendi");
    }
}
