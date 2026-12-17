package com.veresiyepro.service;

/** Girdi geçerli ama bir iş kuralını ihlal ediyor (HTTP 409). */
public class BusinessRuleException extends RuntimeException {

    private final String code;

    public BusinessRuleException(String code, String message) {
        super(message);
        this.code = code;
    }

    public String getCode() {
        return code;
    }
}
