package com.satmis.config;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;
import org.testcontainers.utility.DockerImageName;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;

import static org.assertj.core.api.Assertions.assertThat;

// Runs the real Tomcat, because the forwarded address is resolved there and MockMvc skips it.
// The test connects from loopback, which Tomcat trusts as a proxy just like Caddy on the private Docker network.
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT, properties = {
        "app.rate-limit.login.capacity=1",
        "app.rate-limit.login.period=1h"
})
@ActiveProfiles("prod")
@Testcontainers
class ForwardedClientAddressIT {

    @Container
    @ServiceConnection
    static PostgreSQLContainer postgres = new PostgreSQLContainer(DockerImageName.parse("postgres:16"));

    @DynamicPropertySource
    static void prodProperties(DynamicPropertyRegistry registry) {
        TestProdEnvironment.register(registry);
        TestProdEnvironment.registerSmsAccount(registry);
    }

    private static final int UNAUTHORIZED = 401;
    private static final int TOO_MANY_REQUESTS = 429;

    @LocalServerPort
    private int port;

    private final HttpClient client = HttpClient.newHttpClient();

    @Test
    void login_visitorsBehindSameProxy_haveSeparateLimits() throws Exception {
        assertThat(login("203.0.113.1")).isEqualTo(UNAUTHORIZED);
        assertThat(login("203.0.113.1")).isEqualTo(TOO_MANY_REQUESTS);

        assertThat(login("203.0.113.2")).isEqualTo(UNAUTHORIZED);
    }

    // The proxy appends the address it saw; whatever the visitor sent stays on the left and must not count
    @Test
    void login_visitorSendsMadeUpAddress_isStillLimited() throws Exception {
        assertThat(login("198.51.100.1, 203.0.113.3")).isEqualTo(UNAUTHORIZED);

        assertThat(login("198.51.100.2, 203.0.113.3")).isEqualTo(TOO_MANY_REQUESTS);
    }

    private int login(String forwardedFor) throws Exception {
        HttpRequest request = HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + port + "/api/auth/login"))
                .header("Content-Type", "application/json")
                .header("X-Forwarded-For", forwardedFor)
                .POST(HttpRequest.BodyPublishers.ofString("""
                        {"email": "nobody@satmis.com", "password": "YanlisSifre1"}"""))
                .build();
        return client.send(request, HttpResponse.BodyHandlers.discarding()).statusCode();
    }
}
