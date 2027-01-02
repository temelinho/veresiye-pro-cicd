package com.veresiyepro.service;

import com.veresiyepro.model.MailMessage;

/** Mail gönderen dış servis. Testlerde ve servis ayarlanmamışsa taklidi kullanılır. */
public interface MailSender {

    /** @throws MailException mail gönderilemezse */
    void send(MailMessage message);

    /** true ise gerçekte mail çıkmaz; ekranlar bunu kullanıcıya açıkça söyler. */
    boolean isSimulated();
}
