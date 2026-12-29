package com.veresiyepro.support;

import com.veresiyepro.model.MailMessage;
import com.veresiyepro.service.MailException;
import com.veresiyepro.service.MailSender;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

/** Mail göndermez, gönderilecekleri saklar; istenirse servis hatası taklit eder. */
public final class FakeMailSender implements MailSender {

    public final List<MailMessage> sent = new CopyOnWriteArrayList<>();
    public volatile boolean failing;

    @Override
    public void send(MailMessage message) {
        if (failing) {
            throw new MailException("Taklit servis hatası", null);
        }
        sent.add(message);
    }

    @Override
    public boolean isSimulated() {
        return true;
    }
}
