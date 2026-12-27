package com.stockflow.controller;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;

import com.jayway.jsonpath.JsonPath;
import com.stockflow.entity.Role;
import com.stockflow.entity.User;
import com.stockflow.repository.UserRepository;
import com.stockflow.service.TokenService;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.transaction.annotation.Transactional;

// Shared setup. Requests go through security, controller, service and MySQL.
// @Transactional on a test undoes its database changes at the end.
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
abstract class ApiTest {

    protected static final String PASSWORD = "right-password";

    @Autowired
    protected MockMvc mockMvc;
    @Autowired
    private UserRepository userRepository;
    @Autowired
    private PasswordEncoder passwordEncoder;
    @Autowired
    private TokenService tokenService;

    protected User admin;
    protected User staff;

    @BeforeEach
    void createUsers() {
        String hash = passwordEncoder.encode(PASSWORD);
        admin = userRepository.save(new User("Asha Rao", "asha@example.com", hash, Role.ADMIN));
        staff = userRepository.save(new User("Meera Das", "meera@example.com", hash, Role.STAFF));
    }

    protected ResultActions getAs(User user, String url) throws Exception {
        return send(user, get(url));
    }

    protected ResultActions postAs(User user, String url, String json) throws Exception {
        return send(user, post(url).contentType(MediaType.APPLICATION_JSON).content(json));
    }

    protected ResultActions putAs(User user, String url, String json) throws Exception {
        return send(user, put(url).contentType(MediaType.APPLICATION_JSON).content(json));
    }

    protected ResultActions patchAs(User user, String url, String json) throws Exception {
        return send(user, patch(url).contentType(MediaType.APPLICATION_JSON).content(json));
    }

    // Reads one number from a JSON reply, such as "$.id".
    protected long number(ResultActions result, String path) throws Exception {
        return ((Number) JsonPath.read(result.andReturn().getResponse().getContentAsString(), path)).longValue();
    }

    protected long createProduct(String sku) throws Exception {
        return number(postAs(admin, "/api/products", """
                {"sku": "%s", "name": "Product %s", "category": "Test", "purchasePrice": 450.50,
                 "sellingPrice": 600, "reorderLevel": 10}
                """.formatted(sku, sku)), "$.id");
    }

    protected long createSupplier() throws Exception {
        return number(postAs(admin, "/api/suppliers", "{\"name\": \"Metro Traders\"}"), "$.id");
    }

    private ResultActions send(User user, MockHttpServletRequestBuilder request) throws Exception {
        return mockMvc.perform(request.header("Authorization", "Bearer " + tokenService.createToken(user)));
    }
}
