package com.example.PassDispatch.PassDispatch.dto.bank.response;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class GeneratedApiKeyDTO {
    private Long bankId;
    private String bankCode;
    private String apiKey;
    private String apiKeyPrefix;
    private LocalDateTime createdAt;
}
