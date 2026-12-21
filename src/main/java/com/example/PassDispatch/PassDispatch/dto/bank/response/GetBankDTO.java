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
public class GetBankDTO {
    private Long bankId;
    private String bankCode;
    private String bankName;
    private boolean active;
    private String apiKeyPrefix;
    private LocalDateTime apiKeyCreatedAt;
    private LocalDateTime createdAt;
}
