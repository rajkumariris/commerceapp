package com.commerce.commerceapp.identity;

import com.commerce.commerceapp.identity.internal.repositories.RefreshTokenRepository;
import com.commerce.commerceapp.identity.internal.repositories.UserRepository;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.hamcrest.Matchers.hasItem;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class IdentityIntegrationTest {

    private static final String ADMIN_EMAIL = "admin@commerce.test";
    private static final String ADMIN_PASSWORD = "AdminPass123!";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private RefreshTokenRepository refreshTokenRepository;

    @Autowired
    private IdentityQueryApi identityQueryApi;

    @BeforeEach
    void cleanupNonAdminUsers() {
        refreshTokenRepository.deleteAll();
        userRepository.findAll().stream()
                .filter(user -> !user.getEmail().equals(ADMIN_EMAIL))
                .forEach(userRepository::delete);
    }

    @Test
    void registerDefaultsToCustomerAndSupportsMeAndQueryApi() throws Exception {
        MvcResult result = mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "email": "  Alice@Example.com  ",
                                  "password": "Password123!",
                                  "fullName": "Alice Shopper"
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.tokenType").value("Bearer"))
                .andExpect(jsonPath("$.accessToken").isNotEmpty())
                .andExpect(jsonPath("$.refreshToken").isNotEmpty())
                .andExpect(jsonPath("$.user.email").value("alice@example.com"))
                .andExpect(jsonPath("$.user.fullName").value("Alice Shopper"))
                .andExpect(jsonPath("$.user.enabled").value(true))
                .andExpect(jsonPath("$.user.roles", containsInAnyOrder("CUSTOMER")))
                .andReturn();

        String accessToken = JsonPath.read(result.getResponse().getContentAsString(), "$.accessToken");

        mockMvc.perform(get("/api/v1/auth/me")
                        .header("Authorization", "Bearer " + accessToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value("alice@example.com"))
                .andExpect(jsonPath("$.roles", containsInAnyOrder("CUSTOMER")));

        assertThat(identityQueryApi.findByEmail("ALICE@example.com"))
                .isPresent()
                .get()
                .satisfies(summary -> {
                    assertThat(summary.email()).isEqualTo("alice@example.com");
                    assertThat(summary.roles()).containsExactly(RoleName.CUSTOMER);
                });
    }

    @Test
    void duplicateRegistrationReturnsConflict() throws Exception {
        registerUser("bob@example.com", "Password123!", "Bob Builder");

        mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "email": "bob@example.com",
                                  "password": "OtherPassword1!",
                                  "fullName": "Bob Two"
                                }
                                """))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("EMAIL_ALREADY_EXISTS"));
    }

    @Test
    void invalidRegistrationReturnsFieldErrors() throws Exception {
        mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "email": "not-an-email",
                                  "password": "short",
                                  "fullName": ""
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"))
                .andExpect(jsonPath("$.fieldErrors.email").exists())
                .andExpect(jsonPath("$.fieldErrors.password").exists())
                .andExpect(jsonPath("$.fieldErrors.fullName").exists());
    }

    @Test
    void loginWithValidAndInvalidCredentials() throws Exception {
        registerUser("carol@example.com", "Password123!", "Carol Customer");

        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "email": "carol@example.com",
                                  "password": "Password123!"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accessToken").isNotEmpty())
                .andExpect(jsonPath("$.refreshToken").isNotEmpty())
                .andExpect(jsonPath("$.user.email").value("carol@example.com"));

        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "email": "carol@example.com",
                                  "password": "WrongPassword!"
                                }
                                """))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("INVALID_CREDENTIALS"));
    }

    @Test
    void meWithoutTokenReturnsUnauthorized() throws Exception {
        mockMvc.perform(get("/api/v1/auth/me"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("UNAUTHORIZED"));
    }

    @Test
    void refreshRotatesTokenAndReuseRevokesActiveChain() throws Exception {
        String initialJson = registerUser("dave@example.com", "Password123!", "Dave Buyer");
        String firstRefresh = JsonPath.read(initialJson, "$.refreshToken");

        MvcResult rotatedResult = mockMvc.perform(post("/api/v1/auth/refresh")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"refreshToken": "%s"}
                                """.formatted(firstRefresh)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accessToken").isNotEmpty())
                .andExpect(jsonPath("$.refreshToken").isNotEmpty())
                .andReturn();

        String secondRefresh = JsonPath.read(rotatedResult.getResponse().getContentAsString(), "$.refreshToken");
        assertThat(secondRefresh).isNotEqualTo(firstRefresh);

        // Replaying the already-rotated token must fail and revoke active tokens
        mockMvc.perform(post("/api/v1/auth/refresh")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"refreshToken": "%s"}
                                """.formatted(firstRefresh)))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("REFRESH_TOKEN_REUSED"));

        // The second token must now also be revoked
        mockMvc.perform(post("/api/v1/auth/refresh")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"refreshToken": "%s"}
                                """.formatted(secondRefresh)))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("REFRESH_TOKEN_REUSED"));
    }

    @Test
    void logoutRevokesRefreshToken() throws Exception {
        String initialJson = registerUser("eve@example.com", "Password123!", "Eve Shopper");
        String refreshToken = JsonPath.read(initialJson, "$.refreshToken");

        mockMvc.perform(post("/api/v1/auth/logout")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"refreshToken": "%s"}
                                """.formatted(refreshToken)))
                .andExpect(status().isNoContent());

        mockMvc.perform(post("/api/v1/auth/refresh")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"refreshToken": "%s"}
                                """.formatted(refreshToken)))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void customerCannotAccessAdminEndpoints() throws Exception {
        String customerJson = registerUser("frank@example.com", "Password123!", "Frank Customer");
        String customerAccessToken = JsonPath.read(customerJson, "$.accessToken");

        mockMvc.perform(get("/api/v1/admin/users")
                        .header("Authorization", "Bearer " + customerAccessToken))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("FORBIDDEN"));
    }

    @Test
    void adminCanManageRolesAndStatusWithSafetyGuards() throws Exception {
        String customerJson = registerUser("grace@example.com", "Password123!", "Grace User");
        String customerId = JsonPath.read(customerJson, "$.user.id");
        String customerRefreshToken = JsonPath.read(customerJson, "$.refreshToken");

        String adminJson = loginUser(ADMIN_EMAIL, ADMIN_PASSWORD);
        String adminAccessToken = JsonPath.read(adminJson, "$.accessToken");
        String adminId = JsonPath.read(adminJson, "$.user.id");

        // Admin lists users
        mockMvc.perform(get("/api/v1/admin/users")
                        .header("Authorization", "Bearer " + adminAccessToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[*].email", hasItem("grace@example.com")))
                .andExpect(jsonPath("$.content[*].email", hasItem(ADMIN_EMAIL)));

        // Admin grants SELLER role while keeping CUSTOMER
        mockMvc.perform(put("/api/v1/admin/users/{id}/roles", customerId)
                        .header("Authorization", "Bearer " + adminAccessToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"roles": ["CUSTOMER", "SELLER"]}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.roles", containsInAnyOrder("CUSTOMER", "SELLER")));

        // Refresh token was revoked on role change
        mockMvc.perform(post("/api/v1/auth/refresh")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"refreshToken": "%s"}
                                """.formatted(customerRefreshToken)))
                .andExpect(status().isUnauthorized());

        // User logs back in and now receives updated roles
        String reloginJson = loginUser("grace@example.com", "Password123!");
        String newRefreshToken = JsonPath.read(reloginJson, "$.refreshToken");
        assertThat(JsonPath.<java.util.List<String>>read(reloginJson, "$.user.roles"))
                .containsExactlyInAnyOrder("CUSTOMER", "SELLER");

        // Admin disables user
        mockMvc.perform(patch("/api/v1/admin/users/{id}/status", customerId)
                        .header("Authorization", "Bearer " + adminAccessToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"enabled": false}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.enabled").value(false));

        // Disabled user cannot login or refresh
        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email": "grace@example.com", "password": "Password123!"}
                                """))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("ACCOUNT_DISABLED"));

        mockMvc.perform(post("/api/v1/auth/refresh")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"refreshToken": "%s"}
                                """.formatted(newRefreshToken)))
                .andExpect(status().isUnauthorized());

        // Admin cannot disable self
        mockMvc.perform(patch("/api/v1/admin/users/{id}/status", adminId)
                        .header("Authorization", "Bearer " + adminAccessToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"enabled": false}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("CANNOT_DISABLE_SELF"));

        // Last ADMIN cannot have ADMIN role removed
        mockMvc.perform(put("/api/v1/admin/users/{id}/roles", adminId)
                        .header("Authorization", "Bearer " + adminAccessToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"roles": ["CUSTOMER"]}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("LAST_ADMIN"));
    }

    @Test
    void customerCanRegisterAsSellerAndReceiveUpdatedTokens() throws Exception {
        // Unauthenticated request is rejected
        mockMvc.perform(post("/api/v1/auth/register-seller"))
                .andExpect(status().isUnauthorized());

        String registerJson = registerUser("seller-self@example.com", "Password123!", "Self Seller");
        String customerToken = JsonPath.read(registerJson, "$.accessToken");
        String customerRefreshToken = JsonPath.read(registerJson, "$.refreshToken");

        // Customer registers themselves as seller
        MvcResult sellerResult = mockMvc.perform(post("/api/v1/auth/register-seller")
                        .header("Authorization", "Bearer " + customerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.tokenType").value("Bearer"))
                .andExpect(jsonPath("$.accessToken").isNotEmpty())
                .andExpect(jsonPath("$.refreshToken").isNotEmpty())
                .andExpect(jsonPath("$.user.email").value("seller-self@example.com"))
                .andExpect(jsonPath("$.user.roles", containsInAnyOrder("CUSTOMER", "SELLER")))
                .andReturn();

        String newAccessToken = JsonPath.read(sellerResult.getResponse().getContentAsString(), "$.accessToken");

        // Previous refresh token was revoked when roles changed
        mockMvc.perform(post("/api/v1/auth/refresh")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"refreshToken": "%s"}
                                """.formatted(customerRefreshToken)))
                .andExpect(status().isUnauthorized());

        // Calling register-seller again returns 409 Conflict
        mockMvc.perform(post("/api/v1/auth/register-seller")
                        .header("Authorization", "Bearer " + newAccessToken))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("ALREADY_A_SELLER"));
    }

    private String registerUser(String email, String password, String fullName) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "email": "%s",
                                  "password": "%s",
                                  "fullName": "%s"
                                }
                                """.formatted(email, password, fullName)))
                .andExpect(status().isCreated())
                .andReturn();
        return result.getResponse().getContentAsString();
    }

    private String loginUser(String email, String password) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "email": "%s",
                                  "password": "%s"
                                }
                                """.formatted(email, password)))
                .andExpect(status().isOk())
                .andReturn();
        return result.getResponse().getContentAsString();
    }
}
