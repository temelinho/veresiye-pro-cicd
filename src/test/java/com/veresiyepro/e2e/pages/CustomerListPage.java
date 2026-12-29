package com.veresiyepro.e2e.pages;

import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;

import java.util.List;

public class CustomerListPage extends Page {

    public CustomerListPage(WebDriver driver) {
        super(driver);
    }

    public boolean isOpen() {
        return exists(By.id("customer-form"));
    }

    public CustomerListPage addCustomer(String name, String phone, String email, String limit) {
        type("fullName", name);
        type("phone", phone);
        type("email", email);
        type("creditLimit", limit);
        clickAndLoad(By.id("save-customer"));
        return this;
    }

    public String typedName() {
        return value("fullName");
    }

    public CustomerListPage search(String query) {
        type("search", query);
        clickAndLoad(By.id("search-button"));
        return this;
    }

    public CustomerListPage clearSearch() {
        clickAndLoad(By.id("clear-search"));
        return this;
    }

    public List<String> names() {
        return driver.findElements(By.cssSelector("#customer-table .customer-link")).stream()
                .map(WebElement::getText).toList();
    }

    public boolean isEmpty() {
        return exists(By.id("empty-state"));
    }

    /** Müşterinin satırındaki bütün yazılar: ad, durum, telefon, limit ve bakiye. */
    public String rowOf(String name) {
        return row(name).getText();
    }

    public CustomerCardPage open(String name) {
        String id = row(name).getDomAttribute("data-customer-id");
        clickAndLoad(By.cssSelector("tr[data-customer-id='" + id + "'] .open-account"));
        return new CustomerCardPage(driver);
    }

    public ShopPage openShop() {
        clickAndLoad(By.id("shop-link"));
        return new ShopPage(driver);
    }

    private WebElement row(String name) {
        return driver.findElements(By.className("customer-row")).stream()
                .filter(r -> r.findElement(By.className("customer-link")).getText().equals(name))
                .findFirst().orElseThrow(() -> new AssertionError("Listede yok: " + name));
    }
}
