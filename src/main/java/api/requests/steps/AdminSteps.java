package api.requests.steps;

import api.generators.RandomModelGenerator;
import api.models.CreateUserRequest;
import api.models.CreateUserResponse;
import api.requests.skelethon.Endpoint;
import api.requests.skelethon.requesters.CrudRequester;
import api.requests.skelethon.requesters.ValidatedCrudRequester;
import api.specs.RequestSpecs;
import api.specs.ResponseSpecs;
import common.helpers.StepLogger;

import java.util.List;

public class AdminSteps {
    public static CreateUserRequest createUser() {
        CreateUserRequest userRequest =
                RandomModelGenerator.generate(CreateUserRequest.class);

        return StepLogger.log("Admin creates user " + userRequest.getUsername(), () -> {
                    new ValidatedCrudRequester<CreateUserResponse>(
                            RequestSpecs.adminSpec(),
                            ResponseSpecs.entityWasCreated(),
                            Endpoint.ADMIN_USER)
                            .post(userRequest);

                    return userRequest;
                }
        );
    }

    public static List<CreateUserResponse> getAllUsers() {
        return StepLogger.log("Admin gets all users ", () -> {
            return new ValidatedCrudRequester<CreateUserResponse>(
                    RequestSpecs.adminSpec(),
                    ResponseSpecs.requestReturnsOK(),
                    Endpoint.ADMIN_USER).getAll(CreateUserResponse[].class);
        });
    }

    public static void deleteUser(long userId) {
        StepLogger.log("Admin deletes user with ID " + userId, () -> {
            return new CrudRequester(
                    RequestSpecs.adminSpec(),
                    ResponseSpecs.requestReturnsOK(),
                    Endpoint.ADMIN_USER_BY_ID)
                    .delete(userId);
        });
    }
}
