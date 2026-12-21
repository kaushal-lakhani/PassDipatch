package com.example.PassDispatch.PassDispatch.controller;

import com.example.PassDispatch.PassDispatch.dto.ResourceUpdateDTO;
import com.example.PassDispatch.PassDispatch.dto.order.request.CreateDispatchOrderDTO;
import com.example.PassDispatch.PassDispatch.dto.order.response.GetDispatchOrderDTO;
import com.example.PassDispatch.PassDispatch.exception.BaseException;
import com.example.PassDispatch.PassDispatch.security.BankPrincipal;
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

    public DispatchOrderController(DispatchOrderService dispatchOrderService) {
        this.dispatchOrderService = dispatchOrderService;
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
        dispatchOrderService.verifyOrderOwnership(id, requireBankPrincipal(authentication).bankCode());
        GetDispatchOrderDTO order = dispatchOrderService.getOrder(id);
        return ResponseEntity.status(HttpStatus.OK)
                .body(new ResourceUpdateDTO(HttpStatus.OK.value(), "Dispatch Order Found", order));
    }

    @PostMapping
    public ResponseEntity<ResourceUpdateDTO> createOrder(
            @Valid @RequestBody CreateDispatchOrderDTO dto,
            Authentication authentication
    ) {
        log.atInfo().setMessage("Request received at createOrder").log();
        BankPrincipal bankPrincipal = requireBankPrincipal(authentication);
        if (!bankPrincipal.bankId().equals(dto.getBankId())) {
            throw new BaseException(
                    HttpStatus.FORBIDDEN,
                    "Access denied: cannot create order for another bank",
                    "Bank " + bankPrincipal.bankCode() + " (id=" + bankPrincipal.bankId()
                            + ") attempted to create order for bankId=" + dto.getBankId()
            );
        }
        GetDispatchOrderDTO created = dispatchOrderService.createAndDispatchOrder(dto);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(new ResourceUpdateDTO(HttpStatus.CREATED.value(), "Dispatch Order Processed", created));
    }

    @PostMapping("/{id}/cancel")
    public ResponseEntity<ResourceUpdateDTO> cancelOrder(@PathVariable Long id) {
        log.atInfo().setMessage("Request received to cancel DispatchOrder with ID {}").addArgument(id).log();
        GetDispatchOrderDTO cancelled = dispatchOrderService.cancelOrder(id);
        return ResponseEntity.status(HttpStatus.OK)
                .body(new ResourceUpdateDTO(HttpStatus.OK.value(), "Dispatch Order Cancelled", cancelled));
    }

    private BankPrincipal requireBankPrincipal(Authentication authentication) {
        if (authentication == null || !(authentication.getPrincipal() instanceof BankPrincipal bankPrincipal)) {
            throw new BaseException(
                    HttpStatus.FORBIDDEN,
                    "Access denied: bank API authentication required",
                    "Missing BankPrincipal in Authentication"
            );
        }
        return bankPrincipal;
    }
}
