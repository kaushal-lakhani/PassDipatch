package com.example.PassDispatch.PassDispatch.controller;

import com.example.PassDispatch.PassDispatch.dto.ResourceUpdateDTO;
import com.example.PassDispatch.PassDispatch.dto.bank.request.CreateBankDTO;
import com.example.PassDispatch.PassDispatch.dto.bank.response.GeneratedApiKeyDTO;
import com.example.PassDispatch.PassDispatch.dto.bank.response.GetBankDTO;
import com.example.PassDispatch.PassDispatch.service.BankService;
import jakarta.validation.Valid;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/bank")
@Slf4j
public class BankController {
    private final BankService bankService;

    public BankController(BankService bankService) {
        this.bankService = bankService;
    }

    @GetMapping
    public ResponseEntity<?> getAllBanks(@RequestParam(defaultValue = "0") int pageNo, @RequestParam(defaultValue = "5") int pageSize) {
        log.atInfo().setMessage("Request received at getAllBanks").log();
        return ResponseEntity.status(HttpStatus.OK).body(bankService.getAllBanks(pageNo, pageSize));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ResourceUpdateDTO> getBank(@PathVariable Long id) {
        log.atInfo().setMessage("Request received to get one Bank with ID {}").addArgument(id).log();
        GetBankDTO getBankDTO = bankService.getBank(id);
        return ResponseEntity.status(HttpStatus.OK).body(new ResourceUpdateDTO(HttpStatus.OK.value(), "Bank Found", getBankDTO));
    }

    @PostMapping
    public ResponseEntity<ResourceUpdateDTO> createBank(@Valid @RequestBody CreateBankDTO createBankDTO) {
        log.atInfo().setMessage("Request received at createBank").log();
        GetBankDTO getBankDTO = bankService.createBank(createBankDTO);
        return ResponseEntity.status(HttpStatus.CREATED).body(new ResourceUpdateDTO(HttpStatus.CREATED.value(), "New Bank Created", getBankDTO));
    }

    @PostMapping("/{id}/api-key")
    public ResponseEntity<ResourceUpdateDTO> generateApiKey(@PathVariable Long id) {
        log.atInfo().setMessage("Request received to generate API key for Bank ID {}").addArgument(id).log();
        GeneratedApiKeyDTO generated = bankService.generateApiKey(id);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(new ResourceUpdateDTO(HttpStatus.CREATED.value(), "Bank API Key Generated (previous key invalidated)", generated));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<ResourceUpdateDTO> deleteBank(@PathVariable Long id) {
        bankService.deleteBank(id);
        log.atInfo().setMessage("Request received at deleteBank").log();
        return ResponseEntity.status(HttpStatus.GONE).body(new ResourceUpdateDTO(HttpStatus.GONE.value(), "Bank Deleted.", new Object()));
    }
}
