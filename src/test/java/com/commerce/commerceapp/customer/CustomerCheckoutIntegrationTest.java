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

import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class CustomerCheckoutIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void unauthenticatedRequestsToCartAddressesAndCheckoutAreRejected() throws Exception {
        mockMvc.perform(get("/api/cart")).andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/addresses")).andExpect(status().isUnauthorized());
        mockMvc.perform(post("/api/checkout")).andExpect(status().isUnauthorized());
    }

    @Test
    void customerCanSelectItemsManageAddressesAndCheckout() throws Exception {
        String sellerToken = registerSellerAndGetToken("chk-seller-" + UUID.randomUUID() + "@example.com");
        String customerToken = registerCustomerAndGetToken("chk-cust-" + UUID.randomUUID() + "@example.com");

        // Create an active product with stock = 10
        MvcResult productResult = mockMvc.perform(post("/api/v1/seller/products")
                        .header("Authorization", "Bearer " + sellerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "sku": "CHK-SKU-%s",
                                  "name": "Espresso Machine",
                                  "category": "Kitchen",
                                  "price": 150.00,
                                  "currency": "USD",
                                  "stockQuantity": 10,
                                  "status": "ACTIVE"
                                }
                                """.formatted(UUID.randomUUID().toString().substring(0, 8))))
                .andExpect(status().isCreated())
                .andReturn();
        String productId = JsonPath.read(productResult.getResponse().getContentAsString(), "$.id");

        // Empty cart checkout is rejected
        mockMvc.perform(post("/api/checkout")
                        .header("Authorization", "Bearer " + customerToken))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("EMPTY_CART"));

        // Adding more than stock is rejected
        mockMvc.perform(post("/api/cart/items")
                        .header("Authorization", "Bearer " + customerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"productId": "%s", "quantity": 11}
                                """.formatted(productId)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("INSUFFICIENT_STOCK"));

        // Add 2 items to cart, then update to 3
        mockMvc.perform(post("/api/cart/items")
                        .header("Authorization", "Bearer " + customerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"productId": "%s", "quantity": 2}
                                """.formatted(productId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalItems").value(2))
                .andExpect(jsonPath("$.totalAmount").value(300.00));

        mockMvc.perform(put("/api/cart/items/{productId}", productId)
                        .header("Authorization", "Bearer " + customerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"quantity": 3}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalItems").value(3))
                .andExpect(jsonPath("$.totalAmount").value(450.00))
                .andExpect(jsonPath("$.items[0].available").value(true));

        // Undeliverable country is rejected when adding address
        mockMvc.perform(post("/api/addresses")
                        .header("Authorization", "Bearer " + customerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "fullName": "Jane Doe",
                                  "phoneNumber": "+15551234567",
                                  "line1": "123 Remote St",
                                  "city": "Nowhere",
                                  "state": "NA",
                                  "postalCode": "12345",
                                  "countryCode": "ZZ",
                                  "defaultAddress": true
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("DELIVERY_UNAVAILABLE"));

        // Add valid deliverable address
        MvcResult addrResult = mockMvc.perform(post("/api/addresses")
                        .header("Authorization", "Bearer " + customerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "fullName": "Jane Doe",
                                  "phoneNumber": "+15551234567",
                                  "line1": "742 Evergreen Terrace",
                                  "city": "Springfield",
                                  "state": "IL",
                                  "postalCode": "62704",
                                  "countryCode": "US",
                                  "defaultAddress": true
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.deliverable").value(true))
                .andExpect(jsonPath("$.defaultAddress").value(true))
                .andReturn();
        String addressId = JsonPath.read(addrResult.getResponse().getContentAsString(), "$.id");

        // Fetch saved addresses
        mockMvc.perform(get("/api/addresses")
                        .header("Authorization", "Bearer " + customerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].id").value(addressId))
                .andExpect(jsonPath("$[0].deliverable").value(true));

        // Validate delivery availability endpoint
        mockMvc.perform(get("/api/addresses/{id}/delivery-availability", addressId)
                        .header("Authorization", "Bearer " + customerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.deliverable").value(true));

        // Perform checkout
        mockMvc.perform(post("/api/checkout")
                        .header("Authorization", "Bearer " + customerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"addressId": "%s"}
                                """.formatted(addressId)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.orderId").isNotEmpty())
                .andExpect(jsonPath("$.addressId").value(addressId))
                .andExpect(jsonPath("$.status").value("CONFIRMED"))
                .andExpect(jsonPath("$.totalAmount").value(450.00))
                .andExpect(jsonPath("$.currency").value("USD"))
                .andExpect(jsonPath("$.items", hasSize(1)))
                .andExpect(jsonPath("$.items[0].productId").value(productId))
                .andExpect(jsonPath("$.items[0].quantity").value(3));

        // Cart is cleared after checkout
        mockMvc.perform(get("/api/cart")
                        .header("Authorization", "Bearer " + customerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items", hasSize(0)))
                .andExpect(jsonPath("$.totalItems").value(0));
    }

    @Test
    void checkoutValidatesProductAvailabilityWhenStockDropsBeforeCheckout() throws Exception {
        String sellerToken = registerSellerAndGetToken("chk-seller2-" + UUID.randomUUID() + "@example.com");
        String customerToken = registerCustomerAndGetToken("chk-cust2-" + UUID.randomUUID() + "@example.com");

        MvcResult productResult = mockMvc.perform(post("/api/v1/seller/products")
                        .header("Authorization", "Bearer " + sellerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "sku": "CHK-STK-%s",
                                  "name": "Limited Watch",
                                  "category": "Accessories",
                                  "price": 200.00,
                                  "currency": "USD",
                                  "stockQuantity": 5,
                                  "status": "ACTIVE"
                                }
                                """.formatted(UUID.randomUUID().toString().substring(0, 8))))
                .andExpect(status().isCreated())
                .andReturn();
        String productId = JsonPath.read(productResult.getResponse().getContentAsString(), "$.id");

        mockMvc.perform(post("/api/cart/items")
                        .header("Authorization", "Bearer " + customerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"productId": "%s", "quantity": 4}
                                """.formatted(productId)))
                .andExpect(status().isOk());

        mockMvc.perform(post("/api/addresses")
                        .header("Authorization", "Bearer " + customerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "fullName": "John Smith",
                                  "phoneNumber": "+15559876543",
                                  "line1": "100 Main St",
                                  "city": "Austin",
                                  "state": "TX",
                                  "postalCode": "78701",
                                  "countryCode": "US",
                                  "defaultAddress": true
                                }
                                """))
                .andExpect(status().isCreated());

        // Seller lowers stock to 2 before customer checks out
        mockMvc.perform(patch("/api/v1/seller/products/{id}/stock", productId)
                        .header("Authorization", "Bearer " + sellerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"stockQuantity": 2}
                                """))
                .andExpect(status().isOk());

        // Checkout fails due to insufficient stock
        mockMvc.perform(post("/api/checkout")
                        .header("Authorization", "Bearer " + customerToken))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("INSUFFICIENT_STOCK"));
    }

    private String registerCustomerAndGetToken(String email) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "email": "%s",
                                  "password": "Password123!",
                                  "fullName": "Test Customer"
                                }
                                """.formatted(email)))
                .andExpect(status().isCreated())
                .andReturn();
        return JsonPath.read(result.getResponse().getContentAsString(), "$.accessToken");
    }

    private String registerSellerAndGetToken(String email) throws Exception {
        String customerToken = registerCustomerAndGetToken(email);
        MvcResult sellerResult = mockMvc.perform(post("/api/v1/auth/register-seller")
                        .header("Authorization", "Bearer " + customerToken))
                .andExpect(status().isOk())
                .andReturn();
        return JsonPath.read(sellerResult.getResponse().getContentAsString(), "$.accessToken");
    }
}
