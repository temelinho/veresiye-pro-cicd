package com.veresiyepro.e2e.pages;

import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;

public class ReminderPage extends Page {

    public ReminderPage(WebDriver driver) {
        super(driver);
    }

    public String subject() {
        return value("subject");
    }

    public String body() {
        return value("body");
    }

    public CustomerCardPage send(String body) {
        type("body", body);
        clickAndLoad(By.id("send-reminder"));
        return new CustomerCardPage(driver);
    }
}
