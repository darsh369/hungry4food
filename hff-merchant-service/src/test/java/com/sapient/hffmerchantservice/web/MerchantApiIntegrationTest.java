package com.sapient.hffmerchantservice.web;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.testcontainers.containers.MongoDBContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import static org.hamcrest.Matchers.everyItem;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.is;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Uses the demo data seeder. Skipped when Docker is not available. */
@SpringBootTest(properties = {"eureka.client.enabled=false", "app.seed-demo-data=true",
        "app.storage.local-dir=target/test-uploads"})
@AutoConfigureMockMvc
@Testcontainers(disabledWithoutDocker = true)
class MerchantApiIntegrationTest {

    @Container
    static MongoDBContainer mongo = new MongoDBContainer("mongo:7");

    @DynamicPropertySource
    static void mongoProps(DynamicPropertyRegistry registry) {
        registry.add("spring.data.mongodb.uri", () -> mongo.getReplicaSetUrl("hff_merchant_test"));
    }

    @Autowired
    private MockMvc mvc;

    @Test
    void foodSearchIsScopedToCityAndVegFilter() throws Exception {
        mvc.perform(get("/api/v1/merchant/products/search").param("city", "bengaluru").param("q", "biryani"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(1)))
                .andExpect(jsonPath("$.content[0].restaurant.name", is("Biryani Bliss")));

        mvc.perform(get("/api/v1/merchant/products/search").param("city", "Bengaluru").param("q", "biryani")
                        .param("veg", "true"))
                .andExpect(jsonPath("$.content[0].products[*].veg", everyItem(is(true))));

        // regex injection is matched literally, so nothing comes back
        mvc.perform(get("/api/v1/merchant/products/search").param("city", "Bengaluru").param("q", ".*"))
                .andExpect(jsonPath("$.content", hasSize(0)));
    }

    @Test
    void customerCannotCreateProducts() throws Exception {
        MockMultipartFile data = new MockMultipartFile("data", "", MediaType.APPLICATION_JSON_VALUE,
                "{\"name\":\"X\",\"price\":10,\"category\":\"Y\"}".getBytes());
        mvc.perform(multipart(HttpMethod.POST, "/api/v1/merchant/products").file(data)
                        .header("X-User-Id", "someone").header("X-User-Role", "CUSTOMER"))
                .andExpect(status().isForbidden());
        mvc.perform(multipart(HttpMethod.POST, "/api/v1/merchant/products").file(data))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void merchantCanAddAProductToTheirOwnRestaurant() throws Exception {
        MockMultipartFile data = new MockMultipartFile("data", "", MediaType.APPLICATION_JSON_VALUE,
                "{\"name\":\"Hyderabadi Haleem\",\"price\":199,\"category\":\"Specials\",\"veg\":false}".getBytes());
        mvc.perform(multipart(HttpMethod.POST, "/api/v1/merchant/products").file(data)
                        .header("X-User-Id", "demo-merchant-1").header("X-User-Role", "MERCHANT"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.name", is("Hyderabadi Haleem")));
    }
}
