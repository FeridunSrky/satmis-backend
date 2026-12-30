package com.satmis.user;

import com.jayway.jsonpath.JsonPath;
import com.satmis.TestApi;
import com.satmis.TestJwtSecret;
import com.satmis.sms.SmsException;
import com.satmis.sms.SmsSender;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.ResultActions;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;
import org.testcontainers.utility.DockerImageName;

import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.atLeastOnce;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.reset;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@Import(TestApi.class)
@SpringBootTest
@ActiveProfiles("test")
@AutoConfigureMockMvc
@Testcontainers
class PhoneVerificationIT {

    private static final String SEND = "/api/users/me/phone-verification";
    private static final String CONFIRM = "/api/users/me/phone-verification/confirm";
    private static final Pattern SIX_DIGITS = Pattern.compile("\\b([0-9]{6})\\b");

    @Container
    @ServiceConnection
    static PostgreSQLContainer postgres = new PostgreSQLContainer(DockerImageName.parse("postgres:16"));

    @DynamicPropertySource
    static void jwtProperties(DynamicPropertyRegistry registry) {
        registry.add("app.jwt.secret", TestJwtSecret::random);
    }

    @MockitoBean
    private SmsSender smsSender;

    @Autowired
    private TestApi api;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Test
    void confirm_rightCodeAfterWrongOne_verifiesPhoneOnce() throws Exception {
        String token = api.userToken();
        String phone = phoneOf(token);

        sendCode(token).andExpect(status().isNoContent());
        String code = lastSentCode(phone);

        confirm(token, wrongCodeThan(code))
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.code").value("PHONE_CODE_INVALID"))
                .andExpect(jsonPath("$.message").value("Kod hatalı, 4 deneme hakkınız kaldı"));
        confirm(token, code).andExpect(status().isNoContent());

        api.perform(get("/api/users/me"), token, null).andExpect(jsonPath("$.phoneVerified").value(true))
                .andExpect(jsonPath("$.phoneVerificationEnabled").value(true));
        confirm(token, code).andExpect(status().isConflict());
        sendCode(token).andExpect(status().isConflict());
    }

    @Test
    void sendCode_withinCooldownOrOverDailyLimit_returns429WithRetryAfter() throws Exception {
        String token = api.userToken();

        sendCode(token).andExpect(status().isNoContent());
        sendCode(token)
                .andExpect(status().isTooManyRequests())
                .andExpect(header().string(HttpHeaders.RETRY_AFTER, "60"));

        for (int send = 2; send <= 5; send++) {
            endCooldown(token);
            sendCode(token).andExpect(status().isNoContent());
        }
        endCooldown(token);
        String retryAfter = sendCode(token)
                .andExpect(status().isTooManyRequests())
                .andReturn().getResponse().getHeader(HttpHeaders.RETRY_AFTER);
        assertThat(Long.parseLong(retryAfter)).isGreaterThan(60);
    }

    @Test
    void confirm_tooManyWrongCodes_requiresNewCode() throws Exception {
        String token = api.userToken();
        sendCode(token).andExpect(status().isNoContent());
        String code = lastSentCode(phoneOf(token));

        for (int attempt = 1; attempt < 5; attempt++) {
            confirm(token, wrongCodeThan(code)).andExpect(jsonPath("$.code").value("PHONE_CODE_INVALID"));
        }
        confirm(token, wrongCodeThan(code)).andExpect(jsonPath("$.code").value("PHONE_CODE_EXPIRED"));

        confirm(token, code)
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.code").value("PHONE_CODE_EXPIRED"));
    }

    @Test
    void confirm_expiredCode_returns422Expired() throws Exception {
        String token = api.userToken();
        sendCode(token).andExpect(status().isNoContent());
        String code = lastSentCode(phoneOf(token));
        jdbcTemplate.update("update phone_verification_codes set expires_at = now() - interval '1 second' "
                + "where user_id = ?", api.userIdOf(token));

        confirm(token, code)
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.code").value("PHONE_CODE_EXPIRED"));
    }

    @Test
    void updateProfile_newPhone_dropsVerificationAndOldCodeStopsWorking() throws Exception {
        String token = api.userToken();
        sendCode(token).andExpect(status().isNoContent());
        String code = lastSentCode(phoneOf(token));

        updatePhone(token, "0" + TestApi.uniquePhone().substring(3))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.phoneVerified").value(false));
        confirm(token, code).andExpect(jsonPath("$.code").value("PHONE_CODE_EXPIRED"));

        endCooldown(token);
        sendCode(token).andExpect(status().isNoContent());
        confirm(token, lastSentCode(phoneOf(token))).andExpect(status().isNoContent());
        updatePhone(token, phoneOf(token))
                .andExpect(jsonPath("$.phoneVerified").value(true));
        updatePhone(token, TestApi.uniquePhone())
                .andExpect(jsonPath("$.phoneVerified").value(false));
    }

    @Test
    void sendCode_numberVerifiedOnAnotherAccount_returns409WithoutSms() throws Exception {
        String owner = api.verifiedToken();
        String other = api.userToken();
        updatePhone(other, phoneOf(owner)).andExpect(status().isOk());

        sendCode(other)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value("Bu telefon numarası başka bir hesapta doğrulanmış"));
        verify(smsSender, never()).send(anyString(), anyString());
    }

    @Test
    void sendCode_providerFails_returns503AndDoesNotStartCooldown() throws Exception {
        String token = api.userToken();
        doThrow(new SmsException("provider down")).when(smsSender).send(anyString(), anyString());

        sendCode(token).andExpect(status().isServiceUnavailable());

        reset(smsSender);
        sendCode(token).andExpect(status().isNoContent());
    }

    @Test
    void sendCode_numberSavedBeforeMobileRule_returns422PhoneRequired() throws Exception {
        String token = api.userToken();
        jdbcTemplate.update("update users set phone = '+4915112345678' where id = ?", api.userIdOf(token));

        sendCode(token)
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.code").value("PHONE_REQUIRED"));
    }

    private ResultActions sendCode(String token) throws Exception {
        return api.perform(post(SEND), token, null);
    }

    private ResultActions confirm(String token, String code) throws Exception {
        return api.perform(post(CONFIRM), token, Map.of("code", code));
    }

    private ResultActions updatePhone(String token, String phone) throws Exception {
        return api.perform(put("/api/users/me"), token,
                Map.of("firstName", "Ayşe", "lastName", "Yılmaz", "phone", phone));
    }

    private String phoneOf(String token) throws Exception {
        String response = api.perform(get("/api/users/me"), token, null).andReturn().getResponse().getContentAsString();
        return JsonPath.read(response, "$.phone");
    }

    // The code only exists in the SMS, so it is read from what was handed to the sender
    private String lastSentCode(String phone) {
        ArgumentCaptor<String> text = ArgumentCaptor.forClass(String.class);
        verify(smsSender, atLeastOnce()).send(eq(phone), text.capture());
        Matcher matcher = SIX_DIGITS.matcher(text.getValue());
        assertThat(matcher.find()).as("SMS text contains a six-digit code").isTrue();
        return matcher.group(1);
    }

    private static String wrongCodeThan(String code) {
        return code.equals("000000") ? "111111" : "000000";
    }

    private void endCooldown(String token) throws Exception {
        jdbcTemplate.update("update phone_verification_codes set last_sent_at = last_sent_at - interval '61 seconds' "
                + "where user_id = ?", api.userIdOf(token));
    }
}
