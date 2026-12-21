package com.satmis.sms;

import com.satmis.mail.MailService;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

// Development only: no real SMS is sent, the message shows up in Mailpit. Codes never go to the log.
@Component
@ConditionalOnProperty(name = "app.sms.provider", havingValue = "mail")
@RequiredArgsConstructor
class MailSmsSender implements SmsSender {

    private static final String DEV_SMS_INBOX = "sms@satmis.local";

    private final MailService mailService;

    @Override
    public void send(String phone, String text) {
        if (!mailService.send(DEV_SMS_INBOX, "SMS: " + phone, text)) {
            throw new SmsException("Development SMS could not be delivered to the mail server");
        }
    }
}
