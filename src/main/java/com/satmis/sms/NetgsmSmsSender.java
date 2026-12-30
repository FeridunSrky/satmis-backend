package com.satmis.sms;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.http.MediaType;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.net.http.HttpClient;
import java.util.List;

// Netgsm REST v2. The request and response shapes come from community clients, not Netgsm's own documentation:
// confirm them there before the first real send.
@Component
@ConditionalOnProperty(name = "app.sms.provider", havingValue = "netgsm")
// While verification is off the account details may be missing, so the sender must not be created
@ConditionalOnProperty(name = "app.phone-verification.enabled", havingValue = "true", matchIfMissing = true)
@EnableConfigurationProperties(NetgsmProperties.class)
class NetgsmSmsSender implements SmsSender {

    private static final String SEND_PATH = "/sms/rest/v2/send";
    private static final String SUCCESS_CODE = "00";
    // Turkish characters (ğ, ş, ı) need the Turkish character set
    private static final String TURKISH_ENCODING = "TR";

    private final RestClient restClient;
    private final String header;

    @Autowired
    NetgsmSmsSender(NetgsmProperties properties) {
        this(RestClient.builder()
                .baseUrl(properties.baseUrl().toString())
                .requestFactory(requestFactory(properties))
                .defaultHeaders(headers -> headers.setBasicAuth(properties.usercode(), properties.password()))
                .build(), properties.header());
    }

    // For tests that bind the client to a mock server
    NetgsmSmsSender(RestClient restClient, String header) {
        this.restClient = restClient;
        this.header = header;
    }

    // No retry: sending is not idempotent, a retry after a lost response would deliver the code twice
    @Override
    public void send(String phone, String text) {
        SendRequest request = new SendRequest(header, List.of(new Message(text, providerNumber(phone))),
                TURKISH_ENCODING);
        SendResponse response;
        try {
            response = restClient.post()
                    .uri(SEND_PATH)
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(request)
                    .retrieve()
                    .body(SendResponse.class);
        } catch (RestClientException ex) {
            throw new SmsException("Netgsm could not be reached", ex);
        }
        if (response == null || !SUCCESS_CODE.equals(response.code())) {
            String code = response == null ? "empty response" : response.code();
            throw new SmsException("Netgsm refused the message with code " + code);
        }
    }

    // Netgsm expects the number without the plus sign: 905321234567
    private static String providerNumber(String phone) {
        return phone.substring(1);
    }

    private static JdkClientHttpRequestFactory requestFactory(NetgsmProperties properties) {
        HttpClient httpClient = HttpClient.newBuilder().connectTimeout(properties.connectTimeout()).build();
        JdkClientHttpRequestFactory factory = new JdkClientHttpRequestFactory(httpClient);
        factory.setReadTimeout(properties.readTimeout());
        return factory;
    }

    record SendRequest(String msgheader, List<Message> messages, String encoding) {
    }

    record Message(String msg, String no) {
    }

    // Netgsm also returns jobid and description; only the result code is used
    record SendResponse(String code) {
    }
}
