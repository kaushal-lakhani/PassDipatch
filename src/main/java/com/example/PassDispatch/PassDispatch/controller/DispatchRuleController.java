package com.example.PassDispatch.PassDispatch.controller;

import com.example.PassDispatch.PassDispatch.dto.ResourceUpdateDTO;
import com.example.PassDispatch.PassDispatch.dto.rule.request.CreateDispatchRuleDTO;
import com.example.PassDispatch.PassDispatch.dto.rule.response.GetDispatchRuleDTO;
import com.example.PassDispatch.PassDispatch.service.DispatchRuleService;
import jakarta.validation.Valid;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/dispatch-rule")
@Slf4j
public class DispatchRuleController {

    private final DispatchRuleService dispatchRuleService;

    public DispatchRuleController(DispatchRuleService dispatchRuleService) {
        this.dispatchRuleService = dispatchRuleService;
    }

    @GetMapping
    public ResponseEntity<?> getAllRules(
            @RequestParam(defaultValue = "0") int pageNo,
            @RequestParam(defaultValue = "5") int pageSize
    ) {
        log.atInfo().setMessage("Request received at getAllRules").log();
        return ResponseEntity.status(HttpStatus.OK).body(dispatchRuleService.getAllRules(pageNo, pageSize));
    }

    @GetMapping("/default")
    public ResponseEntity<?> getDefaultRules(
            @RequestParam(defaultValue = "0") int pageNo,
            @RequestParam(defaultValue = "5") int pageSize
    ) {
        log.atInfo().setMessage("Request received at getDefaultRules").log();
        return ResponseEntity.status(HttpStatus.OK).body(dispatchRuleService.getDefaultRules(pageNo, pageSize));
    }

    @GetMapping("/bank/{bankId}")
    public ResponseEntity<?> getBankRules(
            @PathVariable Long bankId,
            @RequestParam(defaultValue = "0") int pageNo,
            @RequestParam(defaultValue = "5") int pageSize
    ) {
        log.atInfo().setMessage("Request received at getBankRules for bank {}").addArgument(bankId).log();
        return ResponseEntity.status(HttpStatus.OK).body(dispatchRuleService.getBankRules(bankId, pageNo, pageSize));
    }

    @PostMapping("/default")
    public ResponseEntity<ResourceUpdateDTO> createDefaultRule(@Valid @RequestBody CreateDispatchRuleDTO dto) {
        log.atInfo().setMessage("Request received at createDefaultRule").log();
        GetDispatchRuleDTO created = dispatchRuleService.createDefaultRule(dto);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(new ResourceUpdateDTO(HttpStatus.CREATED.value(), "Default Dispatch Rule Created", created));
    }

    @PostMapping("/bank/{bankId}")
    public ResponseEntity<ResourceUpdateDTO> createBankRule(
            @PathVariable Long bankId,
            @Valid @RequestBody CreateDispatchRuleDTO dto
    ) {
        log.atInfo().setMessage("Request received at createBankRule for bank {}").addArgument(bankId).log();
        GetDispatchRuleDTO created = dispatchRuleService.createBankRule(bankId, dto);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(new ResourceUpdateDTO(HttpStatus.CREATED.value(), "Bank Dispatch Rule Created", created));
    }

    @DeleteMapping("/{ruleId}")
    public ResponseEntity<ResourceUpdateDTO> deleteRule(@PathVariable Long ruleId) {
        dispatchRuleService.deleteRule(ruleId);
        log.atInfo().setMessage("Request received at deleteRule {}").addArgument(ruleId).log();
        return ResponseEntity.status(HttpStatus.GONE)
                .body(new ResourceUpdateDTO(HttpStatus.GONE.value(), "Dispatch Rule Deleted.", new Object()));
    }
}
