package com.veresiyepro.e2e.pages;

import org.openqa.selenium.By;
import org.openqa.selenium.JavascriptExecutor;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebDriverException;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.WebDriverWait;

import java.time.Duration;

/** Bütün sayfaların ortak davranışları. Testler öğe kimliklerini bilmez, yalnızca sayfa sınıflarını kullanır. */
public abstract class Page {

    protected final WebDriver driver;

    protected Page(WebDriver driver) {
        this.driver = driver;
    }

    protected WebDriverWait waiting() {
        WebDriverWait wait = new WebDriverWait(driver, Duration.ofSeconds(30));
        wait.ignoring(WebDriverException.class);   // sayfa değişirken okunan öğe kaybolabilir
        return wait;
    }

    protected String text(String id) {
        return waiting().until(d -> d.findElement(By.id(id)).getText());
    }

    protected boolean exists(By locator) {
        return !driver.findElements(locator).isEmpty();
    }

    protected void type(String id, String value) {
        WebElement field = driver.findElement(By.id(id));
        field.clear();
        field.sendKeys(value);
    }

    protected String value(String id) {
        return driver.findElement(By.id(id)).getDomProperty("value");
    }

    /** Tıklar ve yeni sayfa tamamen açılana kadar bekler; sabit süreli bekleme yoktur. */
    protected void clickAndLoad(By locator) {
        markCurrentPage();
        driver.findElement(locator).click();
        waitForNewPage();
    }

    /** Tıklar, tarayıcının onay penceresini kabul eder ve yeni sayfayı bekler. */
    protected void clickAndConfirm(By locator) {
        markCurrentPage();
        driver.findElement(locator).click();
        waiting().until(ExpectedConditions.alertIsPresent()).accept();
        waitForNewPage();
    }

    /** Tıklar ve onay penceresinde vazgeçer; sayfa değişmez. */
    protected void clickAndDismiss(By locator) {
        driver.findElement(locator).click();
        waiting().until(ExpectedConditions.alertIsPresent()).dismiss();
    }

    private void markCurrentPage() {
        ((JavascriptExecutor) driver).executeScript("window.oldPage = true");
    }

    private void waitForNewPage() {
        waiting().until(d -> (Boolean) ((JavascriptExecutor) d)
                .executeScript("return !window.oldPage && document.readyState === 'complete'"));
    }

    // ---- her sayfada bulunan bölümler ----

    public String successMessage() {
        return text("flash");
    }

    public String errorMessage() {
        return text("form-error");
    }

    public String shopNameInHeader() {
        return waiting().until(d -> d.findElement(By.className("tagline")).getText());
    }

    public LoginPage logout() {
        clickAndLoad(By.id("logout-button"));
        return new LoginPage(driver);
    }
}
