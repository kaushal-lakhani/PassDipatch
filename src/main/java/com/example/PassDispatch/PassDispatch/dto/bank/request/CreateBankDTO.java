package com.example.PassDispatch.PassDispatch.dto.bank.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class CreateBankDTO {
    @NotBlank(message = "Bank code is required")
    @Size(max = 30, message = "Bank code must not exceed 30 characters")
    private String bankCode;

    @NotBlank(message = "Bank name is required")
    @Size(max = 255, message = "Bank name must not exceed 255 characters")
    private String bankName;
}
