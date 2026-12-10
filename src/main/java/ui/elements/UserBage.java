package ui.elements;

import com.codeborne.selenide.Condition;
import com.codeborne.selenide.SelenideElement;
import lombok.Getter;

@Getter
public class UserBage extends BaseElement {

    private static final String ROLE_SELECTOR = ".badge";

    private final String username;
    private final String role;

    public UserBage(SelenideElement element) {
        super(element);

        role = element.$(ROLE_SELECTOR)
                .shouldBe(Condition.visible)
                .shouldNotBe(Condition.empty)
                .getText();

        username = element.getOwnText().strip();
    }
}