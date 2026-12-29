package com.veresiyepro.e2e;

import com.veresiyepro.e2e.pages.CustomerListPage;
import com.veresiyepro.e2e.pages.LoginPage;
import com.veresiyepro.support.ApiClient;
import com.veresiyepro.support.TestServer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.extension.AfterTestExecutionCallback;
import org.junit.jupiter.api.extension.ExtensionContext;
import org.junit.jupiter.api.extension.RegisterExtension;
import org.openqa.selenium.OutputType;
import org.openqa.selenium.TakesScreenshot;
import org.openqa.selenium.UnexpectedAlertBehaviour;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.chrome.ChromeDriver;
import org.openqa.selenium.chrome.ChromeOptions;

import java.nio.file.Files;
import java.nio.file.Path;

/**
 * E2E testlerinin ortak altyapısı. Her test yeni bir Chrome ile başlar; böylece oturumlar karışmaz.
 * Tarayıcıyı görerek çalıştırmak için: {@code -Dheadless=false}
 */
abstract class BrowserTest {

    private static final Path SCREENSHOTS = Path.of("target", "e2e-screenshots");

    protected WebDriver driver;
    /** Testin konusu olmayan ön hazırlıklar için. */
    protected ApiClient api;

    /** Test başarısız olursa, tarayıcı kapanmadan ekran görüntüsünü saklar. */
    @RegisterExtension
    final AfterTestExecutionCallback screenshotOnFailure = this::saveScreenshotIfFailed;

    @BeforeEach
    void openBrowser() {
        String baseUrl = TestServer.baseUrl();
        api = new ApiClient(baseUrl, TestServer.USER, TestServer.PASSWORD);
        ChromeOptions options = new ChromeOptions();
        options.addArguments("--window-size=1280,1000", "--lang=tr");
        options.setUnhandledPromptBehaviour(UnexpectedAlertBehaviour.IGNORE);
        if (!"false".equals(System.getProperty("headless"))) {
            options.addArguments("--headless=new");
        }
        driver = new ChromeDriver(options);
        driver.get(baseUrl);
    }

    @AfterEach
    void closeBrowser() {
        if (driver != null) {
            driver.quit();
        }
    }

    protected CustomerListPage login() {
        return new LoginPage(driver).login(TestServer.USER, TestServer.PASSWORD);
    }

    private void saveScreenshotIfFailed(ExtensionContext context) throws Exception {
        if (context.getExecutionException().isEmpty() || driver == null) {
            return;
        }
        String name = context.getRequiredTestClass().getSimpleName() + "." + context.getRequiredTestMethod().getName();
        try {
            byte[] image = ((TakesScreenshot) driver).getScreenshotAs(OutputType.BYTES);
            Files.createDirectories(SCREENSHOTS);
            Files.write(SCREENSHOTS.resolve(name + ".png"), image);
        } catch (RuntimeException e) {
            // Görüntü alınamaması asıl test hatasını gizlememeli
            System.err.println("Ekran görüntüsü alınamadı: " + name + " " + e.getMessage());
        }
    }
}
