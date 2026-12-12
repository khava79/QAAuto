package iteration1.api;

import api.dao.UserDao;
import api.models.CreateUserRequest;
import api.requests.skelethon.Endpoint;
import api.requests.skelethon.requesters.CrudRequester;
import api.requests.steps.AdminSteps;
import api.requests.steps.DataBaseSteps;
import api.specs.RequestSpecs;
import api.specs.ResponseSpecs;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

public class DeleteUserTest extends BaseTest {

    @Test
    public void adminCanDeleteUserTest() {
        CreateUserRequest userRequest = AdminSteps.createUser();

        UserDao userDao = DataBaseSteps.getUserByUsername(
                userRequest.getUsername());

        assertNotNull(userDao);

        AdminSteps.deleteUser(userDao.getId());

        assertNull(DataBaseSteps.getUserById(userDao.getId()));
    }

    @Test
    public void unauthorizedUserCannotDeleteUserTest() {
        CreateUserRequest userRequest = AdminSteps.createUser();

        UserDao userDao = DataBaseSteps.getUserByUsername(
                userRequest.getUsername());

        assertNotNull(userDao);

        new CrudRequester(
                RequestSpecs.unauthSpec(),
                ResponseSpecs.requestReturnsUnauthorized(),
                Endpoint.ADMIN_USER_BY_ID)
                .delete(userDao.getId());

        assertNotNull(DataBaseSteps.getUserById(userDao.getId()));
    }

    @Test
    public void regularUserCannotDeleteAnotherUserTest() {
        CreateUserRequest regularUser = AdminSteps.createUser();
        CreateUserRequest anotherUser = AdminSteps.createUser();

        UserDao userDao = DataBaseSteps.getUserByUsername(
                anotherUser.getUsername());

        assertNotNull(userDao);

        new CrudRequester(
                RequestSpecs.authAsUser(
                        regularUser.getUsername(),
                        regularUser.getPassword()),
                ResponseSpecs.requestReturnsForbidden(),
                Endpoint.ADMIN_USER_BY_ID)
                .delete(userDao.getId());

        assertNotNull(DataBaseSteps.getUserById(userDao.getId()));
    }

    @Test
    public void adminCannotDeleteNonExistingUserTest() {
        CreateUserRequest userRequest = AdminSteps.createUser();

        UserDao userDao = DataBaseSteps.getUserByUsername(
                userRequest.getUsername());

        assertNotNull(userDao);

        AdminSteps.deleteUser(userDao.getId());

        assertNull(DataBaseSteps.getUserById(userDao.getId()));

        new CrudRequester(
                RequestSpecs.adminSpec(),
                ResponseSpecs.requestReturnsNotFound(),
                Endpoint.ADMIN_USER_BY_ID)
                .delete(userDao.getId());

        assertNull(DataBaseSteps.getUserById(userDao.getId()));
    }
}
