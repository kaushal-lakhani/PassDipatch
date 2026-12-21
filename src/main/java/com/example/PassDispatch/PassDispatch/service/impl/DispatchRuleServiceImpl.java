package com.example.PassDispatch.PassDispatch.service.impl;

import com.example.PassDispatch.PassDispatch.dto.ResponseListDTO;
import com.example.PassDispatch.PassDispatch.dto.rule.request.CreateDispatchRuleDTO;
import com.example.PassDispatch.PassDispatch.dto.rule.response.DispatchRuleResult;
import com.example.PassDispatch.PassDispatch.dto.rule.response.GetDispatchRuleDTO;
import com.example.PassDispatch.PassDispatch.entity.Bank;
import com.example.PassDispatch.PassDispatch.entity.CustomerType;
import com.example.PassDispatch.PassDispatch.entity.DispatchRule;
import com.example.PassDispatch.PassDispatch.entity.Dispatcher;
import com.example.PassDispatch.PassDispatch.entity.DispatcherServices;
import com.example.PassDispatch.PassDispatch.entity.States;
import com.example.PassDispatch.PassDispatch.exception.BaseException;
import com.example.PassDispatch.PassDispatch.exception.IdNotFoundException;
import com.example.PassDispatch.PassDispatch.repository.BankRepository;
import com.example.PassDispatch.PassDispatch.repository.DispatchRuleRepository;
import com.example.PassDispatch.PassDispatch.repository.DispatcherRepository;
import com.example.PassDispatch.PassDispatch.service.DispatchRuleService;
import com.example.PassDispatch.PassDispatch.service.DispatcherScoringService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@Slf4j
public class DispatchRuleServiceImpl implements DispatchRuleService {

    private final DispatchRuleRepository dispatchRuleRepository;
    private final BankRepository bankRepository;
    private final DispatcherRepository dispatcherRepository;
    private final DispatcherScoringService dispatcherScoringService;

    public DispatchRuleServiceImpl(
            DispatchRuleRepository dispatchRuleRepository,
            BankRepository bankRepository,
            DispatcherRepository dispatcherRepository,
            DispatcherScoringService dispatcherScoringService
    ) {
        this.dispatchRuleRepository = dispatchRuleRepository;
        this.bankRepository = bankRepository;
        this.dispatcherRepository = dispatcherRepository;
        this.dispatcherScoringService = dispatcherScoringService;
    }

    @Override
    public GetDispatchRuleDTO createDefaultRule(CreateDispatchRuleDTO dto) {
        DispatchRule rule = buildRule(null, dto);
        dispatchRuleRepository.save(rule);
        log.atInfo().setMessage("Created default dispatch rule with id {}").addArgument(rule.getRuleId()).log();
        return toDTO(rule);
    }

    @Override
    public GetDispatchRuleDTO createBankRule(Long bankId, CreateDispatchRuleDTO dto) {
        Bank bank = bankRepository.findById(bankId)
                .orElseThrow(() -> new IdNotFoundException(
                        HttpStatus.NOT_FOUND,
                        "Bank with given ID not found",
                        "Bank with ID " + bankId + " not found"
                ));

        DispatchRule rule = buildRule(bank, dto);
        dispatchRuleRepository.save(rule);
        log.atInfo().setMessage("Created bank-specific dispatch rule {} for bank {}")
                .addArgument(rule.getRuleId()).addArgument(bankId).log();
        return toDTO(rule);
    }

    @Override
    public ResponseListDTO getAllRules(int pageNo, int pageSize) {
        Page<GetDispatchRuleDTO> page = dispatchRuleRepository
                .findAll(PageRequest.of(pageNo, pageSize))
                .map(this::toDTO);
        return new ResponseListDTO(page);
    }

    @Override
    public ResponseListDTO getDefaultRules(int pageNo, int pageSize) {
        Page<GetDispatchRuleDTO> page = dispatchRuleRepository
                .findByBankIsNull(PageRequest.of(pageNo, pageSize))
                .map(this::toDTO);
        return new ResponseListDTO(page);
    }

    @Override
    public ResponseListDTO getBankRules(Long bankId, int pageNo, int pageSize) {
        if (!bankRepository.existsById(bankId)) {
            throw new IdNotFoundException(
                    HttpStatus.NOT_FOUND,
                    "Bank with given ID not found",
                    "Bank with ID " + bankId + " not found"
            );
        }
        Page<GetDispatchRuleDTO> page = dispatchRuleRepository
                .findByBankBankId(bankId, PageRequest.of(pageNo, pageSize))
                .map(this::toDTO);
        return new ResponseListDTO(page);
    }

    @Override
    public boolean deleteRule(Long ruleId) {
        DispatchRule rule = dispatchRuleRepository.findById(ruleId)
                .orElseThrow(() -> new IdNotFoundException(
                        HttpStatus.NOT_FOUND,
                        "Dispatch rule with given ID not found",
                        "DispatchRule with ID " + ruleId + " not found"
                ));
        dispatchRuleRepository.delete(rule);
        log.atInfo().setMessage("Deleted dispatch rule with id {}").addArgument(ruleId).log();
        return true;
    }

    @Override
    public DispatchRuleResult resolveDispatch(Long bankId, CustomerType customerType, States destinationState) {
        List<DispatchRule> rules = dispatchRuleRepository
                .findByBankBankIdAndCustomerTypeAndActiveTrueOrderByPriorityAsc(bankId, customerType);
        boolean bankSpecific = !rules.isEmpty();

        if (!bankSpecific) {
            rules = dispatchRuleRepository
                    .findByBankIsNullAndCustomerTypeAndActiveTrueOrderByPriorityAsc(customerType);
        }

        if (rules.isEmpty()) {
            List<Dispatcher> stateCandidates = dispatcherRepository
                    .findByActiveTrueAndServiceableStatesContaining(destinationState)
                    .stream()
                    .filter(d -> d.getServicesOffered() != null && !d.getServicesOffered().isEmpty())
                    .toList();

            if (stateCandidates.isEmpty()) {
                throw new BaseException(
                        HttpStatus.NOT_FOUND,
                        "No eligible dispatcher available for state " + destinationState,
                        "No rule configured and no active dispatcher serves state=" + destinationState
                );
            }

            Dispatcher selected = dispatcherScoringService.selectBestDispatcher(stateCandidates);
            DispatcherServices serviceType = selected.getServicesOffered().iterator().next();
            log.atInfo().setMessage("No rule configured for bankId={}, customerType={}; selected dispatcher {} via scoring for state {}")
                    .addArgument(bankId)
                    .addArgument(customerType)
                    .addArgument(selected.getDispatcherId())
                    .addArgument(destinationState)
                    .log();
            return new DispatchRuleResult(selected, serviceType, false);
        }

        for (DispatchRule rule : rules) {
            Dispatcher preferred = rule.getPreferredDispatcher();
            if (isEligible(preferred, rule, destinationState)) {
                log.atInfo().setMessage("Matched preferred dispatcher {} via {} rule {}")
                        .addArgument(preferred.getDispatcherId())
                        .addArgument(bankSpecific ? "bank-specific" : "default")
                        .addArgument(rule.getRuleId())
                        .log();
                return new DispatchRuleResult(preferred, rule.getServiceType(), bankSpecific);
            }

            List<Dispatcher> candidates = dispatcherRepository
                    .findByActiveTrueAndServicesOfferedContainingAndServiceableStatesContaining(
                            rule.getServiceType(),
                            destinationState
                    );

            if (!candidates.isEmpty()) {
                Dispatcher selected = dispatcherScoringService.selectBestDispatcher(candidates);
                log.atInfo().setMessage("Matched dispatcher {} for service {} in state {} via {} rule {}")
                        .addArgument(selected.getDispatcherId())
                        .addArgument(rule.getServiceType())
                        .addArgument(destinationState)
                        .addArgument(bankSpecific ? "bank-specific" : "default")
                        .addArgument(rule.getRuleId())
                        .log();
                return new DispatchRuleResult(selected, rule.getServiceType(), bankSpecific);
            }
        }

        throw new BaseException(
                HttpStatus.NOT_FOUND,
                "No eligible dispatcher available for state " + destinationState,
                "Rules evaluated for bankId=" + bankId + ", customerType=" + customerType + ", state=" + destinationState + " but no active dispatcher matched"
        );
    }

    private DispatchRule buildRule(Bank bank, CreateDispatchRuleDTO dto) {
        if (dto.getCustomerType() == null || dto.getServiceType() == null) {
            throw new BaseException(
                    HttpStatus.BAD_REQUEST,
                    "Customer type and service type are required",
                    "customerType or serviceType was null"
            );
        }

        int priority = dto.getPriority() != null ? dto.getPriority() : 1;
        if (priority < 1) {
            throw new BaseException(
                    HttpStatus.BAD_REQUEST,
                    "Priority must be at least 1",
                    "Invalid priority: " + priority
            );
        }

        boolean duplicateService = (bank == null)
                ? dispatchRuleRepository.existsByBankIsNullAndCustomerTypeAndServiceTypeAndActiveTrue(
                        dto.getCustomerType(), dto.getServiceType())
                : dispatchRuleRepository.existsByBankBankIdAndCustomerTypeAndServiceTypeAndActiveTrue(
                        bank.getBankId(), dto.getCustomerType(), dto.getServiceType());

        if (duplicateService) {
            throw new BaseException(
                    HttpStatus.CONFLICT,
                    "Service " + dto.getServiceType() + " is already mapped for " + dto.getCustomerType(),
                    "Duplicate serviceType for bankId=" + (bank != null ? bank.getBankId() : "DEFAULT")
            );
        }

        boolean duplicatePriority = (bank == null)
                ? dispatchRuleRepository.existsByBankIsNullAndCustomerTypeAndPriorityAndActiveTrue(
                        dto.getCustomerType(), priority)
                : dispatchRuleRepository.existsByBankBankIdAndCustomerTypeAndPriorityAndActiveTrue(
                        bank.getBankId(), dto.getCustomerType(), priority);

        if (duplicatePriority) {
            throw new BaseException(
                    HttpStatus.CONFLICT,
                    "Priority " + priority + " already exists for " + dto.getCustomerType(),
                    "Duplicate priority for bankId=" + (bank != null ? bank.getBankId() : "DEFAULT")
            );
        }

        DispatchRule rule = new DispatchRule();
        rule.setBank(bank);
        rule.setCustomerType(dto.getCustomerType());
        rule.setServiceType(dto.getServiceType());
        rule.setPriority(priority);

        if (dto.getPreferredDispatcherId() != null) {
            Dispatcher dispatcher = dispatcherRepository.findById(dto.getPreferredDispatcherId())
                    .orElseThrow(() -> new IdNotFoundException(
                            HttpStatus.NOT_FOUND,
                            "Preferred dispatcher with given ID not found",
                            "Dispatcher with ID " + dto.getPreferredDispatcherId() + " not found"
                    ));
            if (!dispatcher.isActive() || !dispatcher.getServicesOffered().contains(dto.getServiceType())) {
                throw new BaseException(
                        HttpStatus.BAD_REQUEST,
                        "Preferred dispatcher is inactive or does not support " + dto.getServiceType(),
                        "Dispatcher ID " + dispatcher.getDispatcherId() + " is not eligible for " + dto.getServiceType()
                );
            }
            rule.setPreferredDispatcher(dispatcher);
        }
        return rule;
    }

    private boolean isEligible(Dispatcher dispatcher, DispatchRule rule, States destinationState) {
        return dispatcher != null
                && dispatcher.isActive()
                && dispatcher.getServicesOffered().contains(rule.getServiceType())
                && dispatcher.getServiceableStates().contains(destinationState);
    }

    private GetDispatchRuleDTO toDTO(DispatchRule rule) {
        return new GetDispatchRuleDTO(
                rule.getRuleId(),
                rule.getBank() != null ? rule.getBank().getBankId() : null,
                rule.getCustomerType(),
                rule.getServiceType(),
                rule.getPreferredDispatcher() != null ? rule.getPreferredDispatcher().getDispatcherId() : null,
                rule.getPriority(),
                rule.isActive(),
                rule.getCreatedAt()
        );
    }
}
