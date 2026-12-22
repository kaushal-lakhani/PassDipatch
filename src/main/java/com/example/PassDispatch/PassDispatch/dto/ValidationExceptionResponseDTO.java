package com.example.PassDispatch.PassDispatch.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;
import java.util.Map;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class ValidationExceptionResponseDTO {
    private int status;
    private String message;
    private String refId;
    private String path;
    private LocalDateTime timestamp = LocalDateTime.now();
    private Map<String, String> errors;

    public ValidationExceptionResponseDTO(int status, String message, String refId, String path, Map<String, String> errors) {
        this.status = status;
        this.message = message;
        this.refId = refId;
        this.path = path;
        this.timestamp = LocalDateTime.now();
        this.errors = errors;
    }
}
