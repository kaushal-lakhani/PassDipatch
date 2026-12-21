package com.example.PassDispatch.PassDispatch.dto;

import lombok.*;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Getter
@Setter
@Builder
public class BaseExceptionResponseDTO {
    private int status;
    private String message;
    private String refId;
    private String path;
    @Builder.Default
    private LocalDateTime timestamp = LocalDateTime.now();
}
