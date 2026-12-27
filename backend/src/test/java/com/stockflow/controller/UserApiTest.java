package com.stockflow.controller;

import static org.hamcrest.Matchers.hasItem;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.ResultActions;

class UserApiTest extends ApiTest {

    private static final String NEW_USER = """
            {"fullName": "Ravi Shah", "email": "Ravi@example.com", "password": "secret-password", "role": "STAFF"}
            """;

    @Test
    void loginReturnsATokenAndNeverThePasswordHash() throws Exception {
        login(PASSWORD)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").isNotEmpty())
                .andExpect(jsonPath("$.user.role").value("ADMIN"))
                .andExpect(jsonPath("$.user.passwordHash").doesNotExist());
    }

    @Test
    void loginWithAWrongPasswordReturns401() throws Exception {
        login("wrong-password")
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error").value("INVALID_CREDENTIALS"));
    }

    @Test
    void aRequestWithoutATokenReturns401() throws Exception {
        mockMvc.perform(get("/api/auth/me"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error").value("UNAUTHORIZED"));
    }

    @Test
    void meReturnsTheLoggedInUser() throws Exception {
        getAs(staff, "/api/auth/me")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value("meera@example.com"));
    }

    @Test
    void staffCannotManageUsers() throws Exception {
        getAs(staff, "/api/users")
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.error").value("FORBIDDEN"));
        postAs(staff, "/api/users", NEW_USER).andExpect(status().isForbidden());
    }

    @Test
    void adminCreatesAUserWhoThenAppearsInTheList() throws Exception {
        postAs(admin, "/api/users", NEW_USER)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.email").value("ravi@example.com"))
                .andExpect(jsonPath("$.active").value(true));

        getAs(admin, "/api/users")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].email").value(hasItem("ravi@example.com")));
    }

    @Test
    void theSameEmailCannotBeUsedTwice() throws Exception {
        postAs(admin, "/api/users", NEW_USER).andExpect(status().isCreated());
        postAs(admin, "/api/users", NEW_USER)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.error").value("EMAIL_ALREADY_USED"));
    }

    @Test
    void invalidFieldsReturn400WithAMessageForEachField() throws Exception {
        postAs(admin, "/api/users", """
                {"fullName": " ", "email": "not-an-email", "password": "short"}
                """)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.fullName").exists())
                .andExpect(jsonPath("$.fieldErrors.email").exists())
                .andExpect(jsonPath("$.fieldErrors.password").exists())
                .andExpect(jsonPath("$.fieldErrors.role").exists());
    }

    @Test
    void adminCanChangeAnotherUserButNotTheirOwnAccount() throws Exception {
        patchAs(admin, "/api/users/" + staff.getId() + "/role", "{\"role\": \"ADMIN\"}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.role").value("ADMIN"));
        patchAs(admin, "/api/users/" + admin.getId() + "/active", "{\"active\": false}")
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.error").value("OWN_ACCOUNT_CHANGE"));
    }

    private ResultActions login(String password) throws Exception {
        return mockMvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                .content("{\"email\": \"asha@example.com\", \"password\": \"%s\"}".formatted(password)));
    }
}
