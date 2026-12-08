package com.sapient.hfforderservice.web;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sapient.hfforderservice.client.MerchantClient;
import com.sapient.hfforderservice.client.MerchantMenu;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.testcontainers.containers.MySQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.math.BigDecimal;
import java.util.List;

import static org.hamcrest.Matchers.is;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Order -> pay -> restaurant accepts -> trending and admin stats, against real MySQL. Needs Docker. */
@SpringBootTest(properties = "eureka.client.enabled=false")
@AutoConfigureMockMvc
@Testcontainers(disabledWithoutDocker = true)
class OrderFlowIntegrationTest {

    @Container
    static MySQLContainer<?> mysql = new MySQLContainer<>("mysql:8.0");

    @DynamicPropertySource
    static void props(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", mysql::getJdbcUrl);
        registry.add("spring.datasource.username", mysql::getUsername);
        registry.add("spring.datasource.password", mysql::getPassword);
    }

    @Autowired
    private MockMvc mvc;

    @Autowired
    private ObjectMapper json;

    @MockBean
    private MerchantClient merchant;

    @Test
    void fullOrderLifecycle() throws Exception {
        when(merchant.menu("r1")).thenReturn(new MerchantMenu(
                new MerchantMenu.Restaurant("r1", "owner-1", "Biryani Bliss", true, new MerchantMenu.Address("Bengaluru")),
                List.of(new MerchantMenu.Product("p1", "Chicken Biryani", new BigDecimal("289"), false, true))));

        String body = """
                {"restaurantId":"r1","items":[{"productId":"p1","quantity":2}],
                 "deliveryAddress":"12 MG Road","paymentMethod":"UPI"}""";
        String created = mvc.perform(post("/api/v1/orders").contentType(MediaType.APPLICATION_JSON).content(body)
                        .header("X-User-Id", "cust-1").header("X-User-Role", "CUSTOMER"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.totalAmount", is(578.0)))
                .andReturn().getResponse().getContentAsString();
        String id = json.readTree(created).get("id").asText();

        mvc.perform(post("/api/v1/orders/" + id + "/pay").contentType(MediaType.APPLICATION_JSON).content("{}")
                        .header("X-User-Id", "cust-1").header("X-User-Role", "CUSTOMER"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status", is("PLACED")));

        mvc.perform(patch("/api/v1/orders/" + id + "/status").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"ACCEPTED\"}")
                        .header("X-User-Id", "owner-1").header("X-User-Role", "MERCHANT"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status", is("ACCEPTED")));

        mvc.perform(get("/api/v1/orders/trending").param("city", "bengaluru"))
                .andExpect(jsonPath("$[0].restaurantName", is("Biryani Bliss")))
                .andExpect(jsonPath("$[0].orderCount", is(1)));

        String stats = mvc.perform(get("/api/v1/orders/admin/stats")
                        .header("X-User-Id", "admin").header("X-User-Role", "ADMIN"))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        JsonNode node = json.readTree(stats);
        org.assertj.core.api.Assertions.assertThat(node.get("totalOrders").asLong()).isEqualTo(1);

        mvc.perform(get("/api/v1/orders/admin/stats").header("X-User-Id", "cust-1").header("X-User-Role", "CUSTOMER"))
                .andExpect(status().isForbidden());
    }
}
