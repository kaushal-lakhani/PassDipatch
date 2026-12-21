package com.example.PassDispatch.PassDispatch.service.impl;

import com.example.PassDispatch.PassDispatch.dto.ResponseListDTO;
import com.example.PassDispatch.PassDispatch.dto.bank.request.CreateBankDTO;
import com.example.PassDispatch.PassDispatch.dto.bank.response.GeneratedApiKeyDTO;
import com.example.PassDispatch.PassDispatch.dto.bank.response.GetBankDTO;
import com.example.PassDispatch.PassDispatch.entity.Bank;
import com.example.PassDispatch.PassDispatch.exception.BaseException;
import com.example.PassDispatch.PassDispatch.exception.IdNotFoundException;
import com.example.PassDispatch.PassDispatch.repository.BankRepository;
import com.example.PassDispatch.PassDispatch.service.BankService;
import com.example.PassDispatch.PassDispatch.util.ApiKeyGenerator;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

@Service
@Slf4j
public class BankServiceImpl implements BankService {

    private final BankRepository bankRepository;
    private final ApiKeyGenerator apiKeyGenerator;

    public BankServiceImpl(BankRepository bankRepository, ApiKeyGenerator apiKeyGenerator) {
        this.bankRepository = bankRepository;
        this.apiKeyGenerator = apiKeyGenerator;
    }

    @Override
    public ResponseListDTO getAllBanks(int pageNo, int pageSize) {
        Page<GetBankDTO> all = bankRepository
                .findAll(PageRequest.of(pageNo, pageSize))
                .map(this::toDTO);
        log.atInfo().setMessage("Got page with config page {} offset {}").addArgument(pageNo).addArgument(pageSize).log();
        return new ResponseListDTO(all);
    }

    @Override
    public GetBankDTO getBank(Long id) {
        return toDTO(findBankOrThrow(id));
    }

    @Override
    @Transactional
    public GetBankDTO createBank(CreateBankDTO createBankDTO) {
        if (createBankDTO.getBankCode() == null || createBankDTO.getBankCode().isBlank()
                || createBankDTO.getBankName() == null || createBankDTO.getBankName().isBlank()) {
            throw new BaseException(
                    HttpStatus.BAD_REQUEST,
                    "Bank code and bank name are required",
                    "Missing bankCode or bankName in CreateBankDTO"
            );
        }

        Bank bank = new Bank();
        bank.setBankCode(createBankDTO.getBankCode().trim().toUpperCase());
        bank.setBankName(createBankDTO.getBankName().trim());
        bankRepository.save(bank);
        log.atInfo().setMessage("New bank created with id {}").addArgument(bank.getBankId()).log();
        return toDTO(bank);
    }

    @Override
    @Transactional
    public GeneratedApiKeyDTO generateApiKey(Long id) {
        Bank bank = findBankOrThrow(id);
        if (!bank.isActive()) {
            throw new BaseException(
                    HttpStatus.BAD_REQUEST,
                    "Cannot generate API key for inactive bank",
                    "Bank ID " + id + " is inactive"
            );
        }

        // Generating a new key overwrites the previous hash so only one API key is valid at a time
        String rawKey = apiKeyGenerator.generateRawKey(bank.getBankCode());
        String hash = apiKeyGenerator.hashKey(rawKey);
        String prefix = apiKeyGenerator.maskKey(rawKey);
        LocalDateTime now = LocalDateTime.now();

        bank.setApiKeyHash(hash);
        bank.setApiKeyPrefix(prefix);
        bank.setApiKeyCreatedAt(now);
        bankRepository.save(bank);

        log.atInfo().setMessage("Generated/rotated API key for bank {} ({})")
                .addArgument(bank.getBankId())
                .addArgument(bank.getBankCode())
                .log();

        return new GeneratedApiKeyDTO(bank.getBankId(), bank.getBankCode(), rawKey, prefix, now);
    }

    @Override
    public boolean verifyApiKey(Long bankId, String rawApiKey) {
        if (bankId == null || rawApiKey == null || rawApiKey.isBlank()) {
            return false;
        }
        Bank bank = findBankOrThrow(bankId);
        if (!bank.isActive() || bank.getApiKeyHash() == null) {
            return false;
        }
        String expectedPrefix = bank.getBankCode().toUpperCase() + "_";
        if (!rawApiKey.startsWith(expectedPrefix)) {
            return false;
        }
        return apiKeyGenerator.matches(rawApiKey, bank.getApiKeyHash());
    }

    @Override
    public boolean deleteBank(Long id) {
        Bank bank = findBankOrThrow(id);
        bankRepository.delete(bank);
        log.atInfo().setMessage("Deleted bank with id {}").addArgument(bank.getBankId()).log();
        return true;
    }

    private Bank findBankOrThrow(Long id) {
        return bankRepository.findById(id)
                .orElseThrow(() -> new IdNotFoundException(
                        HttpStatus.NOT_FOUND,
                        "Bank with given ID not found",
                        "Bank with ID " + id + " Not found"
                ));
    }

    private GetBankDTO toDTO(Bank bank) {
        return new GetBankDTO(
                bank.getBankId(),
                bank.getBankCode(),
                bank.getBankName(),
                bank.isActive(),
                bank.getApiKeyPrefix(),
                bank.getApiKeyCreatedAt(),
                bank.getCreatedAt()
        );
    }
}
