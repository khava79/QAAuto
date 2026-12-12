package iteration1.api;

import api.dao.AccountDao;
import api.dao.comparison.DaoAndModelAssertions;
import api.models.CreateAccountResponse;
import api.models.CreateUserRequest;
import api.requests.skelethon.Endpoint;
import api.requests.skelethon.requesters.CrudRequester;
import api.requests.skelethon.requesters.ValidatedCrudRequester;
import api.requests.steps.AdminSteps;
import api.requests.steps.DataBaseSteps;
import api.specs.RequestSpecs;
import api.specs.ResponseSpecs;
import org.junit.jupiter.api.Test;

public class CreateAccountTest extends BaseTest {

    @Test
    public void userCanCreateAccountTest() {
        CreateUserRequest userRequest = AdminSteps.createUser();

        CreateAccountResponse createAccountResponse =
                new ValidatedCrudRequester<CreateAccountResponse>(
                        RequestSpecs.authAsUser(
                                userRequest.getUsername(),
                                userRequest.getPassword()),
                        ResponseSpecs.entityWasCreated(),
                        Endpoint.ACCOUNTS)
                        .post(null);

        AccountDao accountDao =
                DataBaseSteps.getAccountByAccountNumber(
                        createAccountResponse.getAccountNumber());

        DaoAndModelAssertions.assertThat(
                createAccountResponse, accountDao).match();
    }

    @Test
    public void unauthorizedUserCannotCreateAccountTest() {
        new CrudRequester(
                RequestSpecs.unauthSpec(),
                ResponseSpecs.requestReturnsUnauthorized(),
                Endpoint.ACCOUNTS)
                .post(null);
        
    }

}
