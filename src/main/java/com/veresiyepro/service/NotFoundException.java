package com.veresiyepro.service;

/** İstenen kayıt yok (HTTP 404). */
public class NotFoundException extends RuntimeException {

    public NotFoundException(String message) {
        super(message);
    }

    public static NotFoundException customer(long id) {
        return new NotFoundException("Müşteri bulunamadı: " + id);
    }
}
