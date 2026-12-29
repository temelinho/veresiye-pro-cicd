package com.veresiyepro.e2e.pages;

import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.ui.Select;

import java.util.List;

public class CustomerCardPage extends Page {

    public CustomerCardPage(WebDriver driver) {
        super(driver);
    }

    public String name() {
        return text("customer-name");
    }

    public String phone() {
        return text("customer-phone");
    }

    public String balance() {
        return text("customer-balance");
    }

    public String remainingLimit() {
        return text("remaining-limit");
    }

    public CustomerCardPage writeDebt(String amount, String description) {
        return saveEntry("DEBT", amount, description);
    }

    public CustomerCardPage takePayment(String amount) {
        return saveEntry("PAYMENT", amount, "");
    }

    private CustomerCardPage saveEntry(String type, String amount, String description) {
        new Select(driver.findElement(By.id("entryType"))).selectByValue(type);
        type("amount", amount);
        type("description", description);
        clickAndLoad(By.id("save-entry"));
        return this;
    }

    public String typedAmount() {
        return value("amount");
    }

    /** Hareketlerin tutarları, ekrandaki sırayla. */
    public List<String> entryAmounts() {
        return driver.findElements(By.cssSelector("#entry-table .entry-row .amount")).stream()
                .map(WebElement::getText).toList();
    }

    public boolean isNewestEntryCancelled() {
        return exists(By.cssSelector(".entry-row:first-child.cancelled"));
    }

    public CustomerCardPage cancelNewestEntry() {
        clickAndConfirm(By.cssSelector(".entry-row:first-child .cancel-entry"));
        return this;
    }

    public CustomerCardPage startCancellingButGiveUp() {
        clickAndDismiss(By.cssSelector(".entry-row:first-child .cancel-entry"));
        return this;
    }

    public CustomerCardPage deleteExpectingRefusal() {
        clickAndConfirm(By.id("delete-customer"));
        return this;
    }

    public CustomerListPage delete() {
        clickAndConfirm(By.id("delete-customer"));
        return new CustomerListPage(driver);
    }

    public CustomerEditPage edit() {
        clickAndLoad(By.id("edit-customer"));
        return new CustomerEditPage(driver);
    }

    public ReminderPage remind() {
        clickAndLoad(By.id("remind-customer"));
        return new ReminderPage(driver);
    }

    public CustomerCardPage remindExpectingRefusal() {
        clickAndLoad(By.id("remind-customer"));
        return this;
    }

    public String lastReminder() {
        return text("last-reminder");
    }

    public String flashError() {
        return waiting().until(d -> d.findElement(By.cssSelector("#flash.error")).getText());
    }

    public CustomerListPage backToList() {
        clickAndLoad(By.id("back-link"));
        return new CustomerListPage(driver);
    }
}
