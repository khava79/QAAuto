package iteration1.api;

import api.dao.UserDao;
import api.dao.comparison.DaoAndModelAssertions;
import api.generators.RandomModelGenerator;
import api.models.CreateUserRequest;
import api.models.CreateUserResponse;
import api.models.comparison.ModelAssertions;
import api.requests.skelethon.Endpoint;
import api.requests.skelethon.requesters.CrudRequester;
import api.requests.skelethon.requesters.ValidatedCrudRequester;
import api.requests.steps.AdminSteps;
import api.requests.steps.DataBaseSteps;
import api.specs.RequestSpecs;
import api.specs.ResponseSpecs;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import java.util.List;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertNull;

public class CreateUserTest extends BaseTest {

    @Test
    public void adminCanCreateUserWithCorrectData() {
        CreateUserRequest createUserRequest =
                RandomModelGenerator.generate(CreateUserRequest.class);

        CreateUserResponse createUserResponse =
                new ValidatedCrudRequester<CreateUserResponse>(
                        RequestSpecs.adminSpec(),
                        ResponseSpecs.entityWasCreated(),
                        Endpoint.ADMIN_USER)
                        .post(createUserRequest);

        ModelAssertions.assertThatModels(
                createUserRequest, createUserResponse).match();

        UserDao userDao = DataBaseSteps.getUserByUsername(
                createUserRequest.getUsername());

        DaoAndModelAssertions.assertThat(
                createUserResponse, userDao).match();
    }

    public static Stream<Arguments> userInvalidData() {
        return Stream.of(
                Arguments.of(
                        "   ", "Password33$", "USER", "username",
                        List.of(
                                "must not be blank",
                                "must match \"^[\\w\\.\\-]+$\"")
                ),
                Arguments.of(
                        "ab", "Password33$", "USER", "username",
                        List.of("size must be between 3 and 15")
                ),
                Arguments.of(
                        "abc$", "Password33$", "USER", "username",
                        List.of("must match \"^[\\w\\.\\-]+$\"")
                ),
                Arguments.of(
                        "abc%", "Password33$", "USER", "username",
                        List.of("must match \"^[\\w\\.\\-]+$\"")
                )
        );
    }

    @MethodSource("userInvalidData")
    @ParameterizedTest
    public void adminCanNotCreateUserWithInvalidData(
            String username,
            String password,
            String role,
            String errorKey,
            List<String> errorValues) {

        CreateUserRequest createUserRequest = CreateUserRequest.builder()
                .username(username)
                .password(password)
                .role(role)
                .build();

        new CrudRequester(
                RequestSpecs.adminSpec(),
                ResponseSpecs.requestReturnsBadRequest(errorKey, errorValues),
                Endpoint.ADMIN_USER)
                .post(createUserRequest);

        assertNull(DataBaseSteps.getUserByUsername(
                createUserRequest.getUsername()));
    }

    @Test
    public void unauthorizedUserCannotCreateUserTest() {
        CreateUserRequest createUserRequest =
                RandomModelGenerator.generate(CreateUserRequest.class);

        assertNull(DataBaseSteps.getUserByUsername(
                createUserRequest.getUsername()));

        new CrudRequester(
                RequestSpecs.unauthSpec(),
                ResponseSpecs.requestReturnsUnauthorized(),
                Endpoint.ADMIN_USER)
                .post(createUserRequest);

        assertNull(DataBaseSteps.getUserByUsername(
                createUserRequest.getUsername()));
    }

    @Test
    public void regularUserCannotCreateUserTest() {
        CreateUserRequest regularUser = AdminSteps.createUser();

        CreateUserRequest createUserRequest =
                RandomModelGenerator.generate(CreateUserRequest.class);

        assertNull(DataBaseSteps.getUserByUsername(
                createUserRequest.getUsername()));

        new CrudRequester(
                RequestSpecs.authAsUser(
                        regularUser.getUsername(),
                        regularUser.getPassword()),
                ResponseSpecs.requestReturnsForbidden(),
                Endpoint.ADMIN_USER)
                .post(createUserRequest);

        assertNull(DataBaseSteps.getUserByUsername(
                createUserRequest.getUsername()));
    }
}
