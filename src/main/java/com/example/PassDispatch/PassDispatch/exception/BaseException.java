package com.example.PassDispatch.PassDispatch.exception;

import lombok.Getter;
import org.springframework.http.HttpStatus;

@Getter
public class BaseException extends RuntimeException {
    private HttpStatus status;
    private String debugMessage;
    public BaseException(HttpStatus status, String message, String debugMessage) {
        super(message);
        this.status = status;
        this.debugMessage = debugMessage;
    }
}
