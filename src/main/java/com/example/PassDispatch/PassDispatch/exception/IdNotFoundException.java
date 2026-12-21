package com.example.PassDispatch.PassDispatch.exception;

import org.springframework.http.HttpStatus;

public class IdNotFoundException extends BaseException {
    public IdNotFoundException(HttpStatus status, String message, String debugMessage) {
        super(status, message, debugMessage);
    }
}
