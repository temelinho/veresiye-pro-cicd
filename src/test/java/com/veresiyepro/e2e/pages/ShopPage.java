package com.veresiyepro.e2e.pages;

import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;

public class ShopPage extends Page {

    public ShopPage(WebDriver driver) {
        super(driver);
    }

    public ShopPage save(String shopName, String ownerName) {
        type("shopName", shopName);
        type("ownerName", ownerName);
        clickAndLoad(By.id("save-shop"));
        return this;
    }

    /** Hatırlatma mailinin kalıcı metnini değiştirir. */
    public ShopPage saveReminderTemplate(String subject, String body) {
        clickAndLoad(By.id("template-link"));
        type("subject", subject);
        type("body", body);
        clickAndLoad(By.id("save-template"));
        return this;
    }

    public CustomerListPage backHome() {
        clickAndLoad(By.id("brand"));
        return new CustomerListPage(driver);
    }
}
