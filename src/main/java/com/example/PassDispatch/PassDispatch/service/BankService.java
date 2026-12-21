package com.example.PassDispatch.PassDispatch.service;

import com.example.PassDispatch.PassDispatch.dto.ResponseListDTO;
import com.example.PassDispatch.PassDispatch.dto.bank.request.CreateBankDTO;
import com.example.PassDispatch.PassDispatch.dto.bank.response.GeneratedApiKeyDTO;
import com.example.PassDispatch.PassDispatch.dto.bank.response.GetBankDTO;

public interface BankService {
    ResponseListDTO getAllBanks(int pageNo, int pageSize);
    GetBankDTO getBank(Long id);
    GetBankDTO createBank(CreateBankDTO createBankDTO);
    GeneratedApiKeyDTO generateApiKey(Long id);
    boolean verifyApiKey(Long bankId, String rawApiKey);
    boolean deleteBank(Long id);
}
