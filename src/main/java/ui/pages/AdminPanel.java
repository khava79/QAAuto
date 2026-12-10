package ui.pages;

import com.codeborne.selenide.Condition;
import com.codeborne.selenide.ElementsCollection;
import com.codeborne.selenide.Selectors;
import com.codeborne.selenide.SelenideElement;
import common.helpers.StepLogger;
import common.utils.RetryUtils;
import lombok.Getter;
import org.openqa.selenium.By;
import org.openqa.selenium.support.ui.Quotes;
import ui.elements.UserBage;

import java.util.List;

import static com.codeborne.selenide.Selenide.$;

@Getter
public class AdminPanel extends BasePage<AdminPanel> {
    private SelenideElement adminPanelText = $(Selectors.byText("Admin Panel"));
    private SelenideElement addUserButton = $(Selectors.byText("Add User"));
    private final SelenideElement usersList =
            $(Selectors.byText("All Users")).parent();

    @Override
    public String url() {
        return "/admin";
    }

    public AdminPanel createUser(String username, String password) {
        usernameInput.sendKeys(username);
        passwordInput.sendKeys(password);
        addUserButton.click();
        return this;
    }

    public List<UserBage> getAllUsers() {
        return StepLogger.log("Get all users from Dashboard", () -> {
            ElementsCollection elementsCollection = $(Selectors.byText("All Users")).parent().findAll("li");
            return generatePageElements(elementsCollection, UserBage::new);
        });
    }

    public UserBage findUserByUsername(String username) {
        return RetryUtils.retry("Find user by username " + username,
                () -> {
                    SelenideElement element = getUserElement(username);

                    return element.is(Condition.visible)
                            ? new UserBage(element)
                            : null;
                },
                result -> result != null,
                3,
                1000
        );
    }

    private SelenideElement getUserElement(String username) {
        return usersList.find(By.xpath(
                ".//li[normalize-space(text()[1]) = "
                        + Quotes.escape(username) + "]"
        ));
    }

    public AdminPanel checkUserAbsent(String username) {
        getUserElement(username).shouldNotBe(Condition.exist);
        return this;
    }
}