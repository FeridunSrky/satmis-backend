package com.satmis.config;

import com.satmis.TestApi;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;
import org.testcontainers.utility.DockerImageName;

import java.util.Map;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// Production before the SMS account exists: starts without NETGSM_*, a verified e-mail is enough to list
@Import(TestApi.class)
@SpringBootTest(properties = {"PHONE_VERIFICATION_ENABLED=false", "app.mail.enabled=false"})
@AutoConfigureMockMvc
@ActiveProfiles("prod")
@Testcontainers
class PhoneVerificationDisabledIT {

    @Container
    @ServiceConnection
    static PostgreSQLContainer postgres = new PostgreSQLContainer(DockerImageName.parse("postgres:16"));

    @DynamicPropertySource
    static void prodProperties(DynamicPropertyRegistry registry) {
        TestProdEnvironment.register(registry);
    }

    @Autowired
    private TestApi api;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Test
    void createListing_emailVerifiedPhoneNot_isAccepted() throws Exception {
        String token = emailVerifiedToken();

        api.perform(post("/api/listings"), token, api.listingBody(token)).andExpect(status().isCreated());
    }

    @Test
    void requestImageUpload_emailVerifiedPhoneNot_isAccepted() throws Exception {
        api.perform(post("/api/listing-images"), emailVerifiedToken(),
                        Map.of("contentType", "image/jpeg", "sizeBytes", 1000))
                .andExpect(status().isCreated());
    }

    @Test
    void createListing_emailNotVerified_isStillRejected() throws Exception {
        String token = api.userToken();

        api.perform(post("/api/listings"), token, api.listingBody(token))
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.code").value("EMAIL_NOT_VERIFIED"));
    }

    @Test
    void phoneVerificationEndpoints_whileOff_return422() throws Exception {
        String token = api.userToken();

        api.perform(post("/api/users/me/phone-verification"), token, null)
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.message").value("Telefon doğrulama şu anda kullanılmıyor"));
        api.perform(post("/api/users/me/phone-verification/confirm"), token, Map.of("code", "123456"))
                .andExpect(status().isUnprocessableContent());
    }

    @Test
    void getCurrentUser_whileOff_tellsClientVerificationIsOff() throws Exception {
        api.perform(get("/api/users/me"), api.userToken(), null)
                .andExpect(jsonPath("$.phoneVerified").value(false))
                .andExpect(jsonPath("$.phoneVerificationEnabled").value(false));
    }

    private String emailVerifiedToken() throws Exception {
        String token = api.userToken();
        jdbcTemplate.update("update users set email_verified = true where id = ?", api.userIdOf(token));
        return token;
    }
}
