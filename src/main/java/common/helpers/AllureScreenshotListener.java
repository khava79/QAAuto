package common.helpers;

import com.codeborne.selenide.WebDriverRunner;
import com.codeborne.selenide.logevents.LogEvent;
import io.qameta.allure.Allure;
import io.qameta.allure.selenide.AllureSelenide;
import org.openqa.selenium.OutputType;
import org.openqa.selenium.TakesScreenshot;
import org.openqa.selenium.WebDriverException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class AllureScreenshotListener extends AllureSelenide {

    private static final Logger LOG =
            LoggerFactory.getLogger(AllureScreenshotListener.class);

    @Override
    public void afterEvent(LogEvent event) {
        try {
            if (event.getStatus() == LogEvent.EventStatus.PASS
                    && WebDriverRunner.hasWebDriverStarted()) {

                byte[] screenshot = ((TakesScreenshot)
                        WebDriverRunner.getWebDriver())
                        .getScreenshotAs(OutputType.BYTES);

                Allure.getLifecycle().addAttachment(
                        "Screenshot",
                        "image/png",
                        ".png",
                        screenshot
                );
            }
        } catch (WebDriverException e) {
            LOG.warn("Could not capture screenshot", e);
        } finally {
            super.afterEvent(event);
        }
    }
}