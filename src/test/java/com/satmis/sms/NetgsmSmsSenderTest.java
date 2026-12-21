package com.satmis.sms;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.jsonPath;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withServerError;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

class NetgsmSmsSenderTest {

    private static final String SEND_URL = "https://api.netgsm.test/sms/rest/v2/send";

    private final RestClient.Builder builder = RestClient.builder().baseUrl("https://api.netgsm.test");
    private final MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
    private final NetgsmSmsSender sender = new NetgsmSmsSender(builder.build(), "SATMIS");

    @Test
    void send_acceptedMessage_postsHeaderNumberWithoutPlusAndTurkishEncoding() {
        server.expect(requestTo(SEND_URL))
                .andExpect(method(HttpMethod.POST))
                .andExpect(jsonPath("$.msgheader").value("SATMIS"))
                .andExpect(jsonPath("$.messages[0].no").value("905321234567"))
                .andExpect(jsonPath("$.messages[0].msg").value("Doğrulama kodunuz: 482913"))
                .andExpect(jsonPath("$.encoding").value("TR"))
                .andRespond(withSuccess("{\"code\":\"00\",\"jobid\":\"17377215342605050417149344\"}",
                        MediaType.APPLICATION_JSON));

        sender.send("+905321234567", "Doğrulama kodunuz: 482913");

        server.verify();
    }

    @Test
    void send_providerReturnsErrorCode_throwsSmsException() {
        server.expect(requestTo(SEND_URL))
                .andRespond(withSuccess("{\"code\":\"40\",\"description\":\"header not defined\"}",
                        MediaType.APPLICATION_JSON));

        assertThatThrownBy(() -> sender.send("+905321234567", "kod"))
                .isInstanceOf(SmsException.class)
                .hasMessageContaining("40");
    }

    @Test
    void send_providerUnavailable_throwsSmsException() {
        server.expect(requestTo(SEND_URL)).andRespond(withServerError());

        assertThatThrownBy(() -> sender.send("+905321234567", "kod")).isInstanceOf(SmsException.class);
    }
}
