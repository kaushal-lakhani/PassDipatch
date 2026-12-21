package com.example.PassDispatch.PassDispatch.controller;

import com.example.PassDispatch.PassDispatch.dto.ResourceUpdateDTO;
import com.example.PassDispatch.PassDispatch.dto.order.request.CreateDispatchOrderDTO;
import com.example.PassDispatch.PassDispatch.dto.order.response.GetDispatchOrderDTO;
import com.example.PassDispatch.PassDispatch.exception.BaseException;
import com.example.PassDispatch.PassDispatch.integration.dispatcher.dto.TrackingStatusResponse;
import com.example.PassDispatch.PassDispatch.service.BankService;
import com.example.PassDispatch.PassDispatch.service.DispatchOrderService;
import jakarta.validation.Valid;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/dispatch-order")
@Slf4j
public class DispatchOrderController {

    private final DispatchOrderService dispatchOrderService;
    private final BankService bankService;

    public DispatchOrderController(DispatchOrderService dispatchOrderService, BankService bankService) {
        this.dispatchOrderService = dispatchOrderService;
        this.bankService = bankService;
    }

    @GetMapping
    public ResponseEntity<?> getAllOrders(
            @RequestParam(defaultValue = "0") int pageNo,
            @RequestParam(defaultValue = "5") int pageSize
    ) {
        log.atInfo().setMessage("Request received at getAllOrders").log();
        return ResponseEntity.status(HttpStatus.OK).body(dispatchOrderService.getAllOrders(pageNo, pageSize));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ResourceUpdateDTO> getOrder(@PathVariable Long id, Authentication authentication) {
        log.atInfo().setMessage("Request received to get DispatchOrder with ID {}").addArgument(id).log();
        String bankCode = extractBankCodeIfBankAuth(authentication);
        if (bankCode != null) {
            dispatchOrderService.verifyOrderOwnership(id, bankCode);
        }
        GetDispatchOrderDTO order = dispatchOrderService.getOrder(id);
        return ResponseEntity.status(HttpStatus.OK)
                .body(new ResourceUpdateDTO(HttpStatus.OK.value(), "Dispatch Order Found", order));
    }

    @PostMapping
    public ResponseEntity<ResourceUpdateDTO> createOrder(
            @RequestHeader(value = "X-API-Key", required = false) String apiKey,
            @Valid @RequestBody CreateDispatchOrderDTO dto
    ) {
        log.atInfo().setMessage("Request received at createOrder").log();
        if (apiKey != null && !apiKey.isBlank() && !bankService.verifyApiKey(dto.getBankId(), apiKey)) {
            throw new BaseException(
                    HttpStatus.UNAUTHORIZED,
                    "Invalid or revoked bank API key",
                    "X-API-Key verification failed for bankId=" + dto.getBankId()
            );
        }
        GetDispatchOrderDTO created = dispatchOrderService.createAndDispatchOrder(dto);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(new ResourceUpdateDTO(HttpStatus.CREATED.value(), "Dispatch Order Processed", created));
    }


    @GetMapping("/{id}/track")
    public ResponseEntity<ResourceUpdateDTO> trackOrder(@PathVariable Long id, Authentication authentication) {
        log.atInfo().setMessage("Request received to track DispatchOrder with ID {}").addArgument(id).log();
        String bankCode = extractBankCodeIfBankAuth(authentication);
        if (bankCode != null) {
            dispatchOrderService.verifyOrderOwnership(id, bankCode);
        }
        TrackingStatusResponse tracking = dispatchOrderService.trackOrder(id);
        return ResponseEntity.status(HttpStatus.OK)
                .body(new ResourceUpdateDTO(HttpStatus.OK.value(), "Tracking Status Fetched", tracking));
    }

    @PostMapping("/{id}/cancel")
    public ResponseEntity<ResourceUpdateDTO> cancelOrder(@PathVariable Long id) {
        log.atInfo().setMessage("Request received to cancel DispatchOrder with ID {}").addArgument(id).log();
        GetDispatchOrderDTO cancelled = dispatchOrderService.cancelOrder(id);
        return ResponseEntity.status(HttpStatus.OK)
                .body(new ResourceUpdateDTO(HttpStatus.OK.value(), "Dispatch Order Cancelled", cancelled));
    }

    private String extractBankCodeIfBankAuth(Authentication authentication) {
        if (authentication == null) {
            return null;
        }
        boolean isBankApi = authentication.getAuthorities().stream()
                .anyMatch(a -> "ROLE_BANK_API".equals(a.getAuthority()));
        return isBankApi ? authentication.getName() : null;
    }
}
