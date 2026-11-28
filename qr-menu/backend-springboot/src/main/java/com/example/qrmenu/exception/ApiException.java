package com.example.qrmenu.exception;

import org.springframework.http.HttpStatus;

/** Erreur métier : un code HTTP + un message lisible. Elle est transformée en {"detail": "..."} par GlobalExceptionHandler. */
public class ApiException extends RuntimeException {
    private final HttpStatus status;

    public ApiException(HttpStatus status, String message) {
        super(message);
        this.status = status;
    }

    public HttpStatus getStatus() { return status; }
}
