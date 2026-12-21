package com.example.PassDispatch.PassDispatch.dto.bank.request;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class CreateBankDTO {
    private String bankCode;
    private String bankName;
}
