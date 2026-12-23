package com.commerce.commerceapp.seller;

import com.commerce.commerceapp.seller.internal.repositories.ProductRepository;
import com.commerce.commerceapp.shared.storage.LocalFileStorageService;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class SellerProductIntegrationTest {

        private static final String ADMIN_EMAIL = "admin@commerce.test";
        private static final String ADMIN_PASSWORD = "AdminPass123!";

        @Autowired
        private MockMvc mockMvc;

        @Autowired
        private ProductRepository productRepository;

        @Autowired
        private ProductQueryApi productQueryApi;

        @Autowired
        private LocalFileStorageService localFileStorageService;

        @BeforeEach
        void cleanupProducts() {
                productRepository.deleteAll();
        }

        @Test
        void unauthenticatedAndNonSellerRequestsAreRejected() throws Exception {
                mockMvc.perform(post("/api/v1/seller/products")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("""
                                                {
                                                  "sku": "SKU-UNAUTH-1",
                                                  "name": "Test Product",
                                                  "category": "Electronics",
                                                  "price": 19.99,
                                                  "currency": "USD",
                                                  "stockQuantity": 10
                                                }
                                                """))
                                .andExpect(status().isUnauthorized());

                String customerEmail = "customer-" + UUID.randomUUID() + "@example.com";
                String customerJson = registerUser(customerEmail, "Password123!", "Customer User");
                String customerToken = JsonPath.read(customerJson, "$.accessToken");

                mockMvc.perform(post("/api/v1/seller/products")
                                .header("Authorization", "Bearer " + customerToken)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("""
                                                {
                                                  "sku": "SKU-CUST-1",
                                                  "name": "Test Product",
                                                  "category": "Electronics",
                                                  "price": 19.99,
                                                  "currency": "USD",
                                                  "stockQuantity": 10
                                                }
                                                """))
                                .andExpect(status().isForbidden());
        }

        @Test
        void sellerCanUploadManageAndArchiveProducts() throws Exception {
                String sellerToken = createSellerAndGetToken("seller1-" + UUID.randomUUID() + "@example.com");

        // Create product (defaults to DRAFT, SKU normalized)
        MvcResult createResult = mockMvc.perform(post("/api/v1/seller/products")
                        .header("Authorization", "Bearer " + sellerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "sku": "  sku-mug-01 ",
                                  "name": "Ceramic Mug",
                                  "description": "Handcrafted 350ml mug",
                                  "category": "Home",
                                  "price": 24.50,
                                  "currency": "usd",
                                  "stockQuantity": 50
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNotEmpty())
                .andExpect(jsonPath("$.sku").value("SKU-MUG-01"))
                .andExpect(jsonPath("$.name").value("Ceramic Mug"))
                .andExpect(jsonPath("$.category").value("Home"))
                .andExpect(jsonPath("$.price").value(24.50))
                .andExpect(jsonPath("$.currency").value("USD"))
                .andExpect(jsonPath("$.stockQuantity").value(50))
                .andExpect(jsonPath("$.status").value("DRAFT"))
                .andReturn();

                UUID productId = UUID
                                .fromString(JsonPath.read(createResult.getResponse().getContentAsString(), "$.id"));

                // DRAFT product is not exposed in active product queries
                assertThat(productQueryApi.findActiveById(productId)).isEmpty();

                // Duplicate SKU for same seller fails with 409 Conflict
                mockMvc.perform(post("/api/v1/seller/products")
                                .header("Authorization", "Bearer " + sellerToken)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("""
                                                {
                                                  "sku": "SKU-MUG-01",
                                                  "name": "Duplicate Mug",
                                                  "category": "Home",
                                                  "price": 10.00,
                                                  "currency": "USD",
                                                  "stockQuantity": 5
                                                }
                                                """))
                                .andExpect(status().isConflict())
                                .andExpect(jsonPath("$.code").value("DUPLICATE_SKU"));

                // Create second product directly as ACTIVE
                mockMvc.perform(post("/api/v1/seller/products")
                                .header("Authorization", "Bearer " + sellerToken)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("""
                                                {
                                                  "sku": "SKU-LAMP-02",
                                                  "name": "Desk Lamp",
                                                  "category": "Lighting",
                                                  "price": 45.00,
                                                  "currency": "USD",
                                                  "stockQuantity": 15,
                                                  "status": "ACTIVE"
                                                }
                                                """))
                                .andExpect(status().isCreated())
                                .andExpect(jsonPath("$.status").value("ACTIVE"));

                // List all seller products
                mockMvc.perform(get("/api/v1/seller/products")
                                .header("Authorization", "Bearer " + sellerToken))
                                .andExpect(status().isOk())
                                .andExpect(jsonPath("$.content", hasSize(2)));

                // Filter by status and category
                mockMvc.perform(get("/api/v1/seller/products")
                                .header("Authorization", "Bearer " + sellerToken)
                                .param("status", "ACTIVE")
                                .param("category", "lighting"))
                                .andExpect(status().isOk())
                                .andExpect(jsonPath("$.content", hasSize(1)))
                                .andExpect(jsonPath("$.content[0].sku").value("SKU-LAMP-02"));

                // Get single product
                mockMvc.perform(get("/api/v1/seller/products/{id}", productId)
                                .header("Authorization", "Bearer " + sellerToken))
                                .andExpect(status().isOk())
                                .andExpect(jsonPath("$.sku").value("SKU-MUG-01"));

        // Update product details
        mockMvc.perform(put("/api/v1/seller/products/{id}", productId)
                        .header("Authorization", "Bearer " + sellerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "Ceramic Mug Pro",
                                  "description": "Updated description",
                                  "category": "Kitchen",
                                  "price": 29.99,
                                  "currency": "USD",
                                  "stockQuantity": 40
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Ceramic Mug Pro"))
                .andExpect(jsonPath("$.category").value("Kitchen"))
                .andExpect(jsonPath("$.price").value(29.99))
                .andExpect(jsonPath("$.stockQuantity").value(40));

                // Update status to ACTIVE
                mockMvc.perform(patch("/api/v1/seller/products/{id}/status", productId)
                                .header("Authorization", "Bearer " + sellerToken)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("""
                                                {"status": "ACTIVE"}
                                                """))
                                .andExpect(status().isOk())
                                .andExpect(jsonPath("$.status").value("ACTIVE"));

                assertThat(productQueryApi.findActiveById(productId)).isPresent();

                // Update stock
                mockMvc.perform(patch("/api/v1/seller/products/{id}/stock", productId)
                                .header("Authorization", "Bearer " + sellerToken)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("""
                                                {"stockQuantity": 75}
                                                """))
                                .andExpect(status().isOk())
                                .andExpect(jsonPath("$.stockQuantity").value(75));

                // Archive product
                mockMvc.perform(delete("/api/v1/seller/products/{id}", productId)
                                .header("Authorization", "Bearer " + sellerToken))
                                .andExpect(status().isNoContent());

                mockMvc.perform(get("/api/v1/seller/products/{id}", productId)
                                .header("Authorization", "Bearer " + sellerToken))
                                .andExpect(status().isOk())
                                .andExpect(jsonPath("$.status").value("ARCHIVED"));

                assertThat(productQueryApi.findActiveById(productId)).isEmpty();
        }

        @Test
        void sellerCannotAccessAnotherSellersProductAndValidationIsEnforced() throws Exception {
                String sellerAToken = createSellerAndGetToken("sellerA-" + UUID.randomUUID() + "@example.com");
                String sellerBToken = createSellerAndGetToken("sellerB-" + UUID.randomUUID() + "@example.com");

                // Validation error on invalid payload
                mockMvc.perform(post("/api/v1/seller/products")
                                .header("Authorization", "Bearer " + sellerAToken)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("""
                                                {
                                                  "sku": "",
                                                  "name": "A",
                                                  "category": "",
                                                  "price": 0,
                                                  "currency": "US",
                                                  "stockQuantity": -1
                                                }
                                                """))
                                .andExpect(status().isBadRequest())
                                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));

                MvcResult created = mockMvc.perform(post("/api/v1/seller/products")
                                .header("Authorization", "Bearer " + sellerAToken)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("""
                                                {
                                                  "sku": "SHARED-SKU-1",
                                                  "name": "Seller A Product",
                                                  "category": "Books",
                                                  "price": 15.00,
                                                  "currency": "USD",
                                                  "stockQuantity": 20
                                                }
                                                """))
                                .andExpect(status().isCreated())
                                .andReturn();

                UUID productId = UUID.fromString(JsonPath.read(created.getResponse().getContentAsString(), "$.id"));

                // Different seller can use the same SKU
                mockMvc.perform(post("/api/v1/seller/products")
                                .header("Authorization", "Bearer " + sellerBToken)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("""
                                                {
                                                  "sku": "SHARED-SKU-1",
                                                  "name": "Seller B Product",
                                                  "category": "Books",
                                                  "price": 18.00,
                                                  "currency": "USD",
                                                  "stockQuantity": 12
                                                }
                                                """))
                                .andExpect(status().isCreated());

                // Seller B cannot get, update, or archive Seller A's product
                mockMvc.perform(get("/api/v1/seller/products/{id}", productId)
                                .header("Authorization", "Bearer " + sellerBToken))
                                .andExpect(status().isNotFound())
                                .andExpect(jsonPath("$.code").value("PRODUCT_NOT_FOUND"));

                mockMvc.perform(patch("/api/v1/seller/products/{id}/stock", productId)
                                .header("Authorization", "Bearer " + sellerBToken)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("""
                                                {"stockQuantity": 99}
                                                """))
                                .andExpect(status().isNotFound())
                                .andExpect(jsonPath("$.code").value("PRODUCT_NOT_FOUND"));

                mockMvc.perform(delete("/api/v1/seller/products/{id}", productId)
                                .header("Authorization", "Bearer " + sellerBToken))
                                .andExpect(status().isNotFound())
                                .andExpect(jsonPath("$.code").value("PRODUCT_NOT_FOUND"));
        }

        @Test
        void customerWhoRegistersAsSellerCanImmediatelyUploadProduct() throws Exception {
                String registerJson = registerUser("selfseller-" + UUID.randomUUID() + "@example.com", "Password123!",
                                "Self Seller");
                String customerToken = JsonPath.read(registerJson, "$.accessToken");

                MvcResult becomeSellerResult = mockMvc.perform(post("/api/v1/auth/register-seller")
                                .header("Authorization", "Bearer " + customerToken))
                                .andExpect(status().isOk())
                                .andReturn();

                String sellerToken = JsonPath.read(becomeSellerResult.getResponse().getContentAsString(),
                                "$.accessToken");

                mockMvc.perform(post("/api/v1/seller/products")
                                .header("Authorization", "Bearer " + sellerToken)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("""
                                                {
                                                  "sku": "SELF-SELLER-1",
                                                  "name": "First Product",
                                                  "category": "Crafts",
                                                  "price": 12.50,
                                                  "currency": "USD",
                                                  "stockQuantity": 5
                                                }
                                                """))
                                .andExpect(status().isCreated())
                                .andExpect(jsonPath("$.sku").value("SELF-SELLER-1"))
                                .andExpect(jsonPath("$.status").value("DRAFT"));
        }

        @Test
        void sellerCanUploadLocalImageWhenCreatingAndUpdatingProduct() throws Exception {
                String sellerToken = createSellerAndGetToken("img-seller-" + UUID.randomUUID() + "@example.com");

                byte[] pngBytes = new byte[]{(byte) 0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A};
                MockMultipartFile productPart = new MockMultipartFile(
                                "product",
                                "",
                                MediaType.APPLICATION_JSON_VALUE,
                                """
                                {
                                  "sku": "IMG-SKU-01",
                                  "name": "Photo Frame",
                                  "description": "Wooden photo frame",
                                  "category": "Decor",
                                  "price": 34.99,
                                  "currency": "USD",
                                  "stockQuantity": 12,
                                  "status": "ACTIVE"
                                }
                                """.getBytes(StandardCharsets.UTF_8)
                );
                MockMultipartFile imagePart = new MockMultipartFile(
                                "image",
                                "frame.png",
                                MediaType.IMAGE_PNG_VALUE,
                                pngBytes
                );

                MvcResult createResult = mockMvc.perform(multipart("/api/v1/seller/products")
                                                .file(productPart)
                                                .file(imagePart)
                                                .header("Authorization", "Bearer " + sellerToken))
                                .andExpect(status().isCreated())
                                .andExpect(jsonPath("$.sku").value("IMG-SKU-01"))
                                .andExpect(jsonPath("$.imageUrl").isNotEmpty())
                                .andReturn();

                String responseBody = createResult.getResponse().getContentAsString();
                UUID productId = UUID.fromString(JsonPath.read(responseBody, "$.id"));
                String firstImageUrl = JsonPath.read(responseBody, "$.imageUrl");

                assertThat(firstImageUrl).startsWith("/uploads/products/").endsWith(".png");
                Path firstStoredFile = localFileStorageService.getRootLocation()
                                .resolve(firstImageUrl.substring("/uploads/".length()));
                assertThat(Files.exists(firstStoredFile)).isTrue();

                // Uploaded image is publicly readable
                mockMvc.perform(get(firstImageUrl))
                                .andExpect(status().isOk())
                                .andExpect(content().bytes(pngBytes));

                // Unsupported file type is rejected
                MockMultipartFile invalidFile = new MockMultipartFile(
                                "image",
                                "notes.txt",
                                MediaType.TEXT_PLAIN_VALUE,
                                "not an image".getBytes(StandardCharsets.UTF_8)
                );
                mockMvc.perform(multipart("/api/v1/seller/products/{id}/image", productId)
                                                .file(invalidFile)
                                                .header("Authorization", "Bearer " + sellerToken))
                                .andExpect(status().isBadRequest())
                                .andExpect(jsonPath("$.code").value("UNSUPPORTED_FILE_TYPE"));

                // Replace product image with a JPEG
                byte[] jpegBytes = new byte[]{(byte) 0xFF, (byte) 0xD8, (byte) 0xFF, (byte) 0xE0};
                MockMultipartFile replacementImage = new MockMultipartFile(
                                "image",
                                "frame-new.jpg",
                                MediaType.IMAGE_JPEG_VALUE,
                                jpegBytes
                );
                MvcResult replaceResult = mockMvc.perform(multipart("/api/v1/seller/products/{id}/image", productId)
                                                .file(replacementImage)
                                                .header("Authorization", "Bearer " + sellerToken))
                                .andExpect(status().isOk())
                                .andExpect(jsonPath("$.imageUrl").isNotEmpty())
                                .andReturn();

                String secondImageUrl = JsonPath.read(replaceResult.getResponse().getContentAsString(), "$.imageUrl");
                assertThat(secondImageUrl).startsWith("/uploads/products/").endsWith(".jpg");
                Path secondStoredFile = localFileStorageService.getRootLocation()
                                .resolve(secondImageUrl.substring("/uploads/".length()));
                assertThat(Files.exists(secondStoredFile)).isTrue();
                assertThat(Files.exists(firstStoredFile)).isFalse();

                localFileStorageService.deleteIfLocalUpload(secondImageUrl);
        }

        private String createSellerAndGetToken(String email) throws Exception {
                String registerJson = registerUser(email, "Password123!", "Seller User");
                String userId = JsonPath.read(registerJson, "$.user.id");

                String adminLoginJson = loginUser(ADMIN_EMAIL, ADMIN_PASSWORD);
                String adminToken = JsonPath.read(adminLoginJson, "$.accessToken");

                mockMvc.perform(put("/api/v1/admin/users/{id}/roles", userId)
                                .header("Authorization", "Bearer " + adminToken)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("""
                                                {"roles": ["CUSTOMER", "SELLER"]}
                                                """))
                                .andExpect(status().isOk());

                String reloginJson = loginUser(email, "Password123!");
                return JsonPath.read(reloginJson, "$.accessToken");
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
