package com.veresiyepro.model;

/**
 * Gönderilmeye hazır mail.
 *
 * @param senderName alıcının göreceği gönderen adı (dükkân adı)
 * @param replyTo    yanıtların gideceği dükkân e-postası; girilmemişse null
 */
public record MailMessage(String to, String senderName, String replyTo, String subject, String body) {
}
