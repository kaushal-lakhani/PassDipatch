package com.example.PassDispatch.PassDispatch.service.impl;

import com.example.PassDispatch.PassDispatch.dto.bank.response.GeneratedApiKeyDTO;
import com.example.PassDispatch.PassDispatch.entity.Bank;
import com.example.PassDispatch.PassDispatch.repository.BankRepository;
import com.example.PassDispatch.PassDispatch.util.ApiKeyGenerator;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class BankApiKeyTest {

    @Mock
    private BankRepository bankRepository;

    private ApiKeyGenerator apiKeyGenerator;
    private BankServiceImpl bankService;

    @BeforeEach
    void setUp() {
        apiKeyGenerator = new ApiKeyGenerator();
        bankService = new BankServiceImpl(bankRepository, apiKeyGenerator);
    }

    @Test
    void generatesKeyWithBankCodePrefixAndInvalidatesPreviousKey() {
        Bank bank = new Bank();
        bank.setBankId(1L);
        bank.setBankCode("HDFC");
        bank.setBankName("HDFC Bank");
        bank.setActive(true);

        when(bankRepository.findById(1L)).thenReturn(Optional.of(bank));

        GeneratedApiKeyDTO first = bankService.generateApiKey(1L);
        assertTrue(first.getApiKey().startsWith("HDFC_"));
        assertTrue(bankService.verifyApiKey(1L, first.getApiKey()));

        GeneratedApiKeyDTO second = bankService.generateApiKey(1L);
        assertTrue(second.getApiKey().startsWith("HDFC_"));
        assertNotEquals(first.getApiKey(), second.getApiKey());

        // Old key must be invalid, only latest key is valid
        assertFalse(bankService.verifyApiKey(1L, first.getApiKey()));
        assertTrue(bankService.verifyApiKey(1L, second.getApiKey()));
    }
}
