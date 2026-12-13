package com.bank.bank_backend.exception;

import org.springframework.http.HttpStatus;

/** A rule of the bank was broken (not a bug). Carries the HTTP status to answer with. */
public class BusinessException extends RuntimeException {

    private final HttpStatus status;

    public BusinessException(HttpStatus status, String message) {
        super(message);
        this.status = status;
    }

    public HttpStatus getStatus() { return status; }
}