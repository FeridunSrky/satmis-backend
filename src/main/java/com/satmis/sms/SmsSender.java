package com.satmis.sms;

// The only way out to an SMS provider; the implementation is picked by app.sms.provider (netgsm in prod, mail in dev)
public interface SmsSender {

    // Sends the text to a +905XXXXXXXXX number; throws SmsException when the provider does not accept it
    void send(String phone, String text);
}
