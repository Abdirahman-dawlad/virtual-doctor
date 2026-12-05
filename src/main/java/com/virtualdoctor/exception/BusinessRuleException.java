package com.virtualdoctor.exception;

import org.springframework.http.HttpStatus;

public class BusinessRuleException extends RuntimeException {
    private final HttpStatus status;

    public BusinessRuleException(String message, HttpStatus status) {
        super(message);
        this.status = status;
    }

    public BusinessRuleException(String message) { this(message, HttpStatus.BAD_REQUEST); }

    public HttpStatus getStatus() { return status; }
}
