package com.veresiyepro.service;

/** Mail servisi gönderimi yapamadı (HTTP 502). */
public class MailException extends RuntimeException {

    public MailException(String message, Throwable cause) {
        super(message, cause);
    }
}
