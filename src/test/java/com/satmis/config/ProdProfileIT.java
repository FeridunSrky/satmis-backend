package com.satmis.config;

import com.satmis.TestJwtSecret;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;
import org.testcontainers.utility.DockerImageName;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("prod")
@Testcontainers
class ProdProfileIT {

    @Container
    @ServiceConnection
    static PostgreSQLContainer postgres = new PostgreSQLContainer(DockerImageName.parse("postgres:16"));

    @DynamicPropertySource
    static void prodProperties(DynamicPropertyRegistry registry) {
        registry.add("app.jwt.secret", TestJwtSecret::random);
        registry.add("CORS_ALLOWED_ORIGINS", () -> "https://satmis.example");
        registry.add("MAIL_HOST", () -> "smtp.satmis.example");
        registry.add("MAIL_USERNAME", () -> "satmis");
        registry.add("MAIL_PASSWORD", () -> "unused-in-test");
        registry.add("MAIL_FROM", () -> "no-reply@satmis.example");
        registry.add("FRONTEND_BASE_URL", () -> "https://satmis.example");
        registry.add("STORAGE_ENDPOINT", () -> "https://storage.satmis.example");
        registry.add("STORAGE_BUCKET", () -> "satmis-images");
        registry.add("STORAGE_ACCESS_KEY", () -> "unused-in-test");
        registry.add("STORAGE_SECRET_KEY", () -> "unused-in-test");
        registry.add("STORAGE_PUBLIC_BASE_URL", () -> "https://img.satmis.example");
        registry.add("NETGSM_USERCODE", () -> "8500000000");
        registry.add("NETGSM_PASSWORD", () -> "unused-in-test");
        registry.add("NETGSM_HEADER", () -> "SATMIS");
    }

    @Autowired
    private MockMvc mockMvc;

    @Test
    void apiDocs_prodProfile_isNotExposed() throws Exception {
        mockMvc.perform(get("/v3/api-docs")).andExpect(status().isNotFound());
    }

    @Test
    void swaggerUi_prodProfile_isNotExposed() throws Exception {
        mockMvc.perform(get("/swagger-ui/index.html")).andExpect(status().isNotFound());
    }

    @Test
    void publicEndpoint_prodProfile_isServed() throws Exception {
        mockMvc.perform(get("/api/catalog/brands")).andExpect(status().isOk());
    }
}
