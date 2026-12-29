package com.veresiyepro.e2e.pages;

import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;

public class CustomerEditPage extends Page {

    public CustomerEditPage(WebDriver driver) {
        super(driver);
    }

    public String currentName() {
        return value("fullName");
    }

    public CustomerCardPage save(String name, String phone, String limit) {
        type("fullName", name);
        type("phone", phone);
        type("creditLimit", limit);
        clickAndLoad(By.id("save-edit"));
        return new CustomerCardPage(driver);
    }
}
