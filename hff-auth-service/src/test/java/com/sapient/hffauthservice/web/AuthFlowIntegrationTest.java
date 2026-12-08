package com.sapient.hffauthservice.web;

import com.sapient.hffauthservice.model.OtpPurpose;
import com.sapient.hffauthservice.service.OtpSender;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.testcontainers.containers.MongoDBContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Full register -> verify -> login flow against a real MongoDB. Skipped when Docker is not available. */
@SpringBootTest(properties = {"eureka.client.enabled=false", "app.admin.email="})
@AutoConfigureMockMvc
@Testcontainers(disabledWithoutDocker = true)
class AuthFlowIntegrationTest {

    @Container
    static MongoDBContainer mongo = new MongoDBContainer("mongo:7");

    @DynamicPropertySource
    static void mongoProps(DynamicPropertyRegistry registry) {
        registry.add("spring.data.mongodb.uri", () -> mongo.getReplicaSetUrl("hff_auth_test"));
    }

    @Autowired
    private MockMvc mvc;

    @MockBean
    private OtpSender otpSender;

    @Test
    void registerVerifyLogin() throws Exception {
        String body = """
                {"firstName":"Ravi","lastName":"K","email":"ravi@example.com",
                 "password":"Secret123","phoneNumber":"9876543210","role":"ADMIN"}""";
        mvc.perform(post("/api/v1/auth/register").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isCreated());

        // Cannot log in before verifying
        String login = "{\"email\":\"ravi@example.com\",\"password\":\"Secret123\"}";
        mvc.perform(post("/api/v1/auth/login").contentType(MediaType.APPLICATION_JSON).content(login))
                .andExpect(status().isForbidden());

        ArgumentCaptor<String> otp = ArgumentCaptor.forClass(String.class);
        verify(otpSender).send(eq("ravi@example.com"), otp.capture(), eq(OtpPurpose.VERIFY_ACCOUNT));
        mvc.perform(post("/api/v1/auth/otp/verify").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"ravi@example.com\",\"otp\":\"" + otp.getValue() + "\"}"))
                .andExpect(status().isOk());

        MvcResult result = mvc.perform(post("/api/v1/auth/login").contentType(MediaType.APPLICATION_JSON).content(login))
                .andExpect(status().isOk())
                // The "role":"ADMIN" in the sign-up body was ignored
                .andExpect(jsonPath("$.user.role").value("CUSTOMER"))
                .andReturn();
        assertThat(result.getResponse().getHeader("Set-Cookie")).contains("hff_rt=").contains("HttpOnly");
    }
}
