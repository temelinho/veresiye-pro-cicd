package com.veresiyepro.web;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;

/** Tek esnaf hesabının giriş bilgileri. Parolanın kendisi değil, özeti bellekte tutulur. */
final class Credentials {

    static final String CONTEXT_ATTRIBUTE = "veresiye.credentials";
    static final String DEFAULT_USER = "esnaf";

    private final byte[] user;
    private final byte[] password;

    Credentials(String user, String password) {
        this.user = sha256(user);
        this.password = sha256(password);
    }

    /** Karşılaştırma sabit sürelidir; yanıt süresinden doğru karakter sayısı anlaşılamaz. */
    boolean matches(String user, String password) {
        if (user == null || password == null) {
            return false;
        }
        boolean userOk = MessageDigest.isEqual(this.user, sha256(user));
        boolean passwordOk = MessageDigest.isEqual(this.password, sha256(password));
        return userOk & passwordOk;
    }

    private static byte[] sha256(String value) {
        try {
            return MessageDigest.getInstance("SHA-256").digest(value.getBytes(StandardCharsets.UTF_8));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}
