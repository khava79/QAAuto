package iteration1.api;

import api.models.CreateUserRequest;
import api.models.CreateUserResponse;
import api.requests.skelethon.Endpoint;
import api.requests.skelethon.requesters.CrudRequester;
import api.requests.steps.AdminSteps;
import api.specs.RequestSpecs;
import api.specs.ResponseSpecs;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

public class GetUsersTest extends BaseTest {

    @Test
    public void adminCanGetAllUsersTest() {
        CreateUserRequest userRequest = AdminSteps.createUser();

        List<CreateUserResponse> users = AdminSteps.getAllUsers();

        assertThat(users)
                .extracting(CreateUserResponse::getUsername)
                .contains(userRequest.getUsername());
    }

    @Test
    public void unauthorizedUserCannotGetAllUsersTest() {
        new CrudRequester(
                RequestSpecs.unauthSpec(),
                ResponseSpecs.requestReturnsUnauthorized(),
                Endpoint.ADMIN_USER)
                .getAll(CreateUserResponse[].class);
    }

    @Test
    public void regularUserCannotGetAllUsersTest() {
        CreateUserRequest userRequest = AdminSteps.createUser();

        new CrudRequester(
                RequestSpecs.authAsUser(
                        userRequest.getUsername(),
                        userRequest.getPassword()),
                ResponseSpecs.requestReturnsForbidden(),
                Endpoint.ADMIN_USER)
                .getAll(CreateUserResponse[].class);
    }
}
