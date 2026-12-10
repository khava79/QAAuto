
package ui.pages;

import com.codeborne.selenide.Condition;
import com.codeborne.selenide.SelenideElement;


import static com.codeborne.selenide.Selenide.$;

public class LoginPage extends BasePage<LoginPage> {

    private final SelenideElement button = $("button");

    @Override
    public String url() {
        return "/login";
    }

    public LoginPage login(String username, String password) {
        usernameInput.shouldBe(Condition.visible, Condition.enabled)
                .setValue(username);

        passwordInput.shouldBe(Condition.visible, Condition.enabled)
                .setValue(password);

        button.shouldHave(Condition.exactText("Login"))
                .shouldBe(Condition.visible, Condition.enabled)
                .click();
        return this;
    }
}
