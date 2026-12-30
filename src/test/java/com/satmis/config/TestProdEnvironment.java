package com.satmis.config;

import com.satmis.TestJwtSecret;
import org.springframework.test.context.DynamicPropertyRegistry;

// The variables a production server must provide, with values that reach no real service
final class TestProdEnvironment {

    private TestProdEnvironment() {
    }

    static void register(DynamicPropertyRegistry registry) {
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
    }

    static void registerSmsAccount(DynamicPropertyRegistry registry) {
        registry.add("NETGSM_USERCODE", () -> "8500000000");
        registry.add("NETGSM_PASSWORD", () -> "unused-in-test");
        registry.add("NETGSM_HEADER", () -> "SATMIS");
    }
}
