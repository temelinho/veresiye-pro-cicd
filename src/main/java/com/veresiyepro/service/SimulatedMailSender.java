package com.veresiyepro.service;

import com.veresiyepro.model.MailMessage;

import java.util.logging.Logger;

/** Gerçek servis bağlanana kadar kullanılan taklit: hiçbir yere mail göndermez. */
public class SimulatedMailSender implements MailSender {

    private static final Logger LOG = Logger.getLogger(SimulatedMailSender.class.getName());

    @Override
    public void send(MailMessage message) {
        // Alıcı ve metin kişisel veri olduğu için loga yazılmaz
        LOG.info("Deneme modu: hatırlatma maili taklit edildi, gerçek mail gönderilmedi");
    }

    @Override
    public boolean isSimulated() {
        return true;
    }
}
