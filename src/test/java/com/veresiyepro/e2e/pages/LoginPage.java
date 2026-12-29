package com.veresiyepro.e2e.pages;

import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;

public class LoginPage extends Page {

    public LoginPage(WebDriver driver) {
        super(driver);
    }

    public boolean isOpen() {
        return exists(By.id("login-form"));
    }

    public CustomerListPage login(String user, String password) {
        submit(user, password);
        return new CustomerListPage(driver);
    }

    public LoginPage loginExpectingError(String user, String password) {
        submit(user, password);
        return this;
    }

    private void submit(String user, String password) {
        type("username", user);
        type("password", password);
        clickAndLoad(By.id("login-button"));
    }
}
