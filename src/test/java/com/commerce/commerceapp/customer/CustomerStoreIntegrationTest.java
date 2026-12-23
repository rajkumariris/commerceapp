package com.commerce.commerceapp.customer;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.util.UUID;

import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class CustomerStoreIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void storeListsOnlyActiveProductsAndSupportsCategoryFilterAndDetailView() throws Exception {
        String sellerToken = registerSellerAndGetToken("store-seller-" + UUID.randomUUID() + "@example.com");
        String uniqueCategory = "Electronics-" + UUID.randomUUID().toString().substring(0, 8);

        // Create ACTIVE product in stock
        MvcResult activeResult = mockMvc.perform(post("/api/v1/seller/products")
                        .header("Authorization", "Bearer " + sellerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "sku": "STORE-ACT-%s",
                                  "name": "Wireless Headphones",
                                  "description": "Noise cancelling headphones",
                                  "category": "%s",
                                  "price": 129.99,
                                  "currency": "USD",
                                  "stockQuantity": 15,
                                  "status": "ACTIVE"
                                }
                                """.formatted(UUID.randomUUID().toString().substring(0, 8), uniqueCategory)))
                .andExpect(status().isCreated())
                .andReturn();
        String activeId = JsonPath.read(activeResult.getResponse().getContentAsString(), "$.id");

        // Create ACTIVE out-of-stock product
        MvcResult outOfStockResult = mockMvc.perform(post("/api/v1/seller/products")
                        .header("Authorization", "Bearer " + sellerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "sku": "STORE-OOS-%s",
                                  "name": "Mechanical Keyboard",
                                  "category": "%s",
                                  "price": 89.00,
                                  "currency": "USD",
                                  "stockQuantity": 0,
                                  "status": "ACTIVE"
                                }
                                """.formatted(UUID.randomUUID().toString().substring(0, 8), uniqueCategory)))
                .andExpect(status().isCreated())
                .andReturn();
        String outOfStockId = JsonPath.read(outOfStockResult.getResponse().getContentAsString(), "$.id");

        // Create DRAFT product (must NOT appear in customer store)
        MvcResult draftResult = mockMvc.perform(post("/api/v1/seller/products")
                        .header("Authorization", "Bearer " + sellerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "sku": "STORE-DRF-%s",
                                  "name": "Draft Tablet",
                                  "category": "%s",
                                  "price": 299.00,
                                  "currency": "USD",
                                  "stockQuantity": 5,
                                  "status": "DRAFT"
                                }
                                """.formatted(UUID.randomUUID().toString().substring(0, 8), uniqueCategory)))
                .andExpect(status().isCreated())
                .andReturn();
        String draftId = JsonPath.read(draftResult.getResponse().getContentAsString(), "$.id");

        // Create ACTIVE product then archive it (must NOT appear in customer store)
        MvcResult archivedResult = mockMvc.perform(post("/api/v1/seller/products")
                        .header("Authorization", "Bearer " + sellerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "sku": "STORE-ARC-%s",
                                  "name": "Old Mouse",
                                  "category": "%s",
                                  "price": 19.00,
                                  "currency": "USD",
                                  "stockQuantity": 3,
                                  "status": "ACTIVE"
                                }
                                """.formatted(UUID.randomUUID().toString().substring(0, 8), uniqueCategory)))
                .andExpect(status().isCreated())
                .andReturn();
        String archivedId = JsonPath.read(archivedResult.getResponse().getContentAsString(), "$.id");

        mockMvc.perform(delete("/api/v1/seller/products/{id}", archivedId)
                        .header("Authorization", "Bearer " + sellerToken))
                .andExpect(status().isNoContent());

        // Guest can list store products filtered by category (case-insensitive)
        mockMvc.perform(get("/api/v1/store/products")
                        .param("category", uniqueCategory.toLowerCase()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(2)))
                .andExpect(jsonPath("$.content[*].id", hasItem(activeId)))
                .andExpect(jsonPath("$.content[*].id", hasItem(outOfStockId)))
                .andExpect(jsonPath("$.content[*].id", not(hasItem(draftId))))
                .andExpect(jsonPath("$.content[*].id", not(hasItem(archivedId))));

        // Detail endpoint returns active product with inStock=true
        mockMvc.perform(get("/api/v1/store/products/{id}", activeId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(activeId))
                .andExpect(jsonPath("$.name").value("Wireless Headphones"))
                .andExpect(jsonPath("$.inStock").value(true));

        // Detail endpoint returns inStock=false when stockQuantity is 0
        mockMvc.perform(get("/api/v1/store/products/{id}", outOfStockId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(outOfStockId))
                .andExpect(jsonPath("$.inStock").value(false));

        // Draft and archived products return 404 from store detail endpoint
        mockMvc.perform(get("/api/v1/store/products/{id}", draftId))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("PRODUCT_NOT_FOUND"));

        mockMvc.perform(get("/api/v1/store/products/{id}", archivedId))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("PRODUCT_NOT_FOUND"));
    }

    private String registerSellerAndGetToken(String email) throws Exception {
        MvcResult registerResult = mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "email": "%s",
                                  "password": "Password123!",
                                  "fullName": "Store Seller"
                                }
                                """.formatted(email)))
                .andExpect(status().isCreated())
                .andReturn();

        String customerToken = JsonPath.read(registerResult.getResponse().getContentAsString(), "$.accessToken");

        MvcResult sellerResult = mockMvc.perform(post("/api/v1/auth/register-seller")
                        .header("Authorization", "Bearer " + customerToken))
                .andExpect(status().isOk())
                .andReturn();

        return JsonPath.read(sellerResult.getResponse().getContentAsString(), "$.accessToken");
    }
}
