package com.example.PassDispatch.PassDispatch.service.impl;

import com.example.PassDispatch.PassDispatch.dto.ResponseListDTO;
import com.example.PassDispatch.PassDispatch.dto.order.request.CreateDispatchOrderDTO;
import com.example.PassDispatch.PassDispatch.dto.order.response.GetDispatchOrderDTO;
import com.example.PassDispatch.PassDispatch.dto.rule.response.DispatchRuleResult;
import com.example.PassDispatch.PassDispatch.entity.Bank;
import com.example.PassDispatch.PassDispatch.entity.DispatchOrder;
import com.example.PassDispatch.PassDispatch.entity.Dispatcher;
import com.example.PassDispatch.PassDispatch.entity.OrderStatus;
import com.example.PassDispatch.PassDispatch.entity.Product;
import com.example.PassDispatch.PassDispatch.exception.BaseException;
import com.example.PassDispatch.PassDispatch.exception.IdNotFoundException;
import com.example.PassDispatch.PassDispatch.integration.dispatcher.DispatcherClient;
import com.example.PassDispatch.PassDispatch.integration.dispatcher.DispatcherClientFactory;
import com.example.PassDispatch.PassDispatch.integration.dispatcher.dto.CancelDispatchResponse;
import com.example.PassDispatch.PassDispatch.integration.dispatcher.dto.DispatchResponse;
import com.example.PassDispatch.PassDispatch.integration.dispatcher.dto.TrackingStatusResponse;
import com.example.PassDispatch.PassDispatch.repository.BankRepository;
import com.example.PassDispatch.PassDispatch.repository.DispatchOrderRepository;
import com.example.PassDispatch.PassDispatch.repository.ProductRepository;
import com.example.PassDispatch.PassDispatch.service.DispatchOrderService;
import com.example.PassDispatch.PassDispatch.service.DispatchRuleService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

@Service
@Slf4j
public class DispatchOrderServiceImpl implements DispatchOrderService {

    private final DispatchOrderRepository dispatchOrderRepository;
    private final BankRepository bankRepository;
    private final ProductRepository productRepository;
    private final DispatchRuleService dispatchRuleService;
    private final DispatcherClientFactory dispatcherClientFactory;

    public DispatchOrderServiceImpl(
            DispatchOrderRepository dispatchOrderRepository,
            BankRepository bankRepository,
            ProductRepository productRepository,
            DispatchRuleService dispatchRuleService,
            DispatcherClientFactory dispatcherClientFactory) {
        this.dispatchOrderRepository = dispatchOrderRepository;
        this.bankRepository = bankRepository;
        this.productRepository = productRepository;
        this.dispatchRuleService = dispatchRuleService;
        this.dispatcherClientFactory = dispatcherClientFactory;
    }

    @Override
    @Transactional
    public GetDispatchOrderDTO createAndDispatchOrder(CreateDispatchOrderDTO dto) {
        validateCreateOrder(dto);

        Bank bank = bankRepository.findById(dto.getBankId())
                .orElseThrow(() -> new IdNotFoundException(
                        HttpStatus.NOT_FOUND,
                        "Bank with given ID not found",
                        "Bank with ID " + dto.getBankId() + " not found"));

        if (!bank.isActive()) {
            throw new BaseException(
                    HttpStatus.BAD_REQUEST,
                    "Bank is inactive",
                    "Bank ID " + bank.getBankId() + " is inactive");
        }

        if (dispatchOrderRepository.existsByBankOrderRef(dto.getBankOrderRef().trim())) {
            throw new BaseException(
                    HttpStatus.CONFLICT,
                    "Order with bankOrderRef " + dto.getBankOrderRef() + " already exists",
                    "Duplicate bankOrderRef: " + dto.getBankOrderRef());
        }

        Product product = productRepository.findByIdForUpdate(dto.getProductId())
                .orElseThrow(() -> new IdNotFoundException(
                        HttpStatus.NOT_FOUND,
                        "Product with given ID not found",
                        "Product with ID " + dto.getProductId() + " not found"));

        if (!product.isActive() || product.getStockQuantity() <= 0) {
            throw new BaseException(
                    HttpStatus.BAD_REQUEST,
                    "Product is unavailable or out of stock",
                    "Product ID " + product.getProductId() + " active=" + product.isActive() + ", stock="
                            + product.getStockQuantity());
        }

        DispatchRuleResult ruleResult = dispatchRuleService.resolveDispatch(
                bank.getBankId(),
                dto.getCustomerType(),
                dto.getDestinationState());

        Dispatcher dispatcher = ruleResult.getDispatcher();

        product.setStockQuantity(product.getStockQuantity() - 1);
        product.setUpdatedAt(LocalDateTime.now());
        productRepository.save(product);

        DispatchOrder order = new DispatchOrder();
        order.setBankOrderRef(dto.getBankOrderRef().trim());
        order.setBank(bank);
        order.setProduct(product);
        order.setDispatcher(dispatcher);
        order.setServiceType(ruleResult.getServiceType());
        order.setDestinationState(dto.getDestinationState());
        order.setCustomerType(dto.getCustomerType());
        order.setRecipientName(dto.getRecipientName().trim());
        order.setRecipientPhone(dto.getRecipientPhone().trim());
        order.setDeliveryAddress(dto.getDeliveryAddress().trim());
        order.setPincode(dto.getPincode().trim());
        order.setStatus(OrderStatus.ASSIGNED);
        dispatchOrderRepository.save(order);

        DispatcherClient client = dispatcherClientFactory.getClient(dispatcher);
        DispatchResponse response = client.dispatch(order, dispatcher);

        LocalDateTime now = LocalDateTime.now();
        if (response != null && response.isSuccess()) {
            order.setTrackingId(response.getTrackingId());
            order.setStatus(response.getStatus() != null ? response.getStatus() : OrderStatus.DISPATCHED);
            order.setDispatchedAt(now);
            order.setUpdatedAt(now);
        } else {
            // Keep status as RECEIVED with chosen dispatcher so scheduler can retry up to 3 times
            order.setStatus(OrderStatus.RECEIVED);
            order.setFailureReason(response != null ? response.getMessage() : "Empty response from dispatcher");
            order.setUpdatedAt(now);
        }

        dispatchOrderRepository.save(order);
        log.atInfo().setMessage("Processed order {} with status {} and dispatcher {}")
                .addArgument(order.getOrderId())
                .addArgument(order.getStatus())
                .addArgument(dispatcher.getName())
                .log();

        return toDTO(order);
    }

    @Override
    public ResponseListDTO getAllOrders(int pageNo, int pageSize) {
        Page<GetDispatchOrderDTO> page = dispatchOrderRepository
                .findAll(PageRequest.of(pageNo, pageSize))
                .map(this::toDTO);
        return new ResponseListDTO(page);
    }

    @Override
    public GetDispatchOrderDTO getOrder(Long id) {
        return toDTO(findOrderOrThrow(id));
    }

    @Override
    @Transactional
    public TrackingStatusResponse trackOrder(Long id) {
        DispatchOrder order = findOrderOrThrow(id);
        if (order.getDispatcher() == null || order.getTrackingId() == null) {
            throw new BaseException(
                    HttpStatus.BAD_REQUEST,
                    "Order has not been dispatched yet",
                    "Order ID " + id + " has no dispatcher or trackingId");
        }

        DispatcherClient client = dispatcherClientFactory.getClient(order.getDispatcher());
        TrackingStatusResponse tracking = client.track(order.getTrackingId(), order.getDispatcher());

        if (tracking != null && tracking.getStatus() != null && tracking.getStatus() != order.getStatus()) {
            LocalDateTime now = LocalDateTime.now();
            order.setStatus(tracking.getStatus());
            order.setUpdatedAt(now);
            if (tracking.getStatus() == OrderStatus.DELIVERED && order.getDeliveredOn() == null) {
                order.setDeliveredOn(now);
            }
            dispatchOrderRepository.save(order);
        }

        return tracking;
    }

    @Override
    @Transactional
    public GetDispatchOrderDTO retryDispatch(Long id) {
        DispatchOrder order = findOrderOrThrow(id);
        if (order.getStatus() != OrderStatus.RECEIVED || order.getDispatcher() == null) {
            return toDTO(order);
        }

        int attempt = order.getRetryCount() + 1;
        order.setRetryCount(attempt);
        Dispatcher dispatcher = order.getDispatcher();

        DispatcherClient client = dispatcherClientFactory.getClient(dispatcher);
        DispatchResponse response = client.dispatch(order, dispatcher);

        LocalDateTime now = LocalDateTime.now();
        if (response != null && response.isSuccess()) {
            order.setTrackingId(response.getTrackingId());
            order.setStatus(response.getStatus() != null ? response.getStatus() : OrderStatus.DISPATCHED);
            order.setDispatchedAt(now);
            order.setFailureReason(null);
            order.setUpdatedAt(now);
            log.atInfo().setMessage("Retry #{} succeeded for order {} -> trackingId={}")
                    .addArgument(attempt).addArgument(id).addArgument(order.getTrackingId()).log();
        } else {
            String reason = response != null ? response.getMessage() : "Empty response from dispatcher";
            if (attempt >= 3) {
                order.setStatus(OrderStatus.FAILED);
                order.setFailureReason("Failed after 3 retries due to dispatcher issue: " + reason);
                order.setUpdatedAt(now);

                Product product = order.getProduct();
                product.setStockQuantity(product.getStockQuantity() + 1);
                product.setUpdatedAt(now);
                productRepository.save(product);

                log.atError().setMessage("Order {} marked FAILED after {} retries: {}")
                        .addArgument(id).addArgument(attempt).addArgument(reason).log();
            } else {
                order.setStatus(OrderStatus.RECEIVED);
                order.setFailureReason(reason);
                order.setUpdatedAt(now);
                log.atWarn().setMessage("Retry #{} failed for order {}, keeping RECEIVED: {}")
                        .addArgument(attempt).addArgument(id).addArgument(reason).log();
            }
        }

        dispatchOrderRepository.save(order);
        return toDTO(order);
    }

    @Override
    @Transactional
    public GetDispatchOrderDTO cancelOrder(Long id) {
        DispatchOrder order = findOrderOrThrow(id);
        if (order.getStatus() == OrderStatus.DELIVERED || order.getStatus() == OrderStatus.CANCELLED || order.getStatus() == OrderStatus.FAILED) {
            throw new BaseException(
                    HttpStatus.BAD_REQUEST,
                    "Cannot cancel order in status " + order.getStatus(),
                    "Order ID " + id + " cannot be cancelled in status " + order.getStatus());
        }

        if (order.getDispatcher() != null && order.getTrackingId() != null) {
            DispatcherClient client = dispatcherClientFactory.getClient(order.getDispatcher());
            CancelDispatchResponse cancelResponse = client.cancel(order.getTrackingId(), order.getDispatcher());
            if (cancelResponse == null || !cancelResponse.isCancelled()) {
                throw new BaseException(
                        HttpStatus.BAD_GATEWAY,
                        "Dispatcher refused cancellation",
                        cancelResponse != null ? cancelResponse.getMessage() : "Null cancel response");
            }
        }

        LocalDateTime now = LocalDateTime.now();
        if (order.getStatus() != OrderStatus.FAILED) {
            Product product = order.getProduct();
            product.setStockQuantity(product.getStockQuantity() + 1);
            product.setUpdatedAt(now);
            productRepository.save(product);
        }

        order.setStatus(OrderStatus.CANCELLED);
        order.setUpdatedAt(now);
        dispatchOrderRepository.save(order);

        log.atInfo().setMessage("Cancelled order {}").addArgument(id).log();
        return toDTO(order);
    }

    @Override
    public void verifyOrderOwnership(Long orderId, String bankCode) {
        DispatchOrder order = findOrderOrThrow(orderId);
        if (order.getBank() == null || !order.getBank().getBankCode().equalsIgnoreCase(bankCode)) {
            throw new BaseException(
                    HttpStatus.FORBIDDEN,
                    "Access denied: order does not belong to your bank",
                    "Bank " + bankCode + " attempted to access orderId=" + orderId
            );
        }
    }

    private void validateCreateOrder(CreateDispatchOrderDTO dto) {
        if (isBlank(dto.getBankOrderRef())
                || dto.getBankId() == null
                || dto.getProductId() == null
                || dto.getCustomerType() == null
                || dto.getDestinationState() == null
                || isBlank(dto.getRecipientName())
                || isBlank(dto.getRecipientPhone())
                || isBlank(dto.getDeliveryAddress())
                || isBlank(dto.getPincode())) {
            throw new BaseException(
                    HttpStatus.BAD_REQUEST,
                    "All required order fields must be provided",
                    "Missing required fields in CreateDispatchOrderDTO");
        }
    }

    private boolean isBlank(String val) {
        return val == null || val.isBlank();
    }

    private DispatchOrder findOrderOrThrow(Long id) {
        return dispatchOrderRepository.findById(id)
                .orElseThrow(() -> new IdNotFoundException(
                        HttpStatus.NOT_FOUND,
                        "Dispatch order with given ID not found",
                        "DispatchOrder with ID " + id + " not found"));
    }

    private GetDispatchOrderDTO toDTO(DispatchOrder order) {
        return new GetDispatchOrderDTO(
                order.getOrderId(),
                order.getBankOrderRef(),
                order.getBank() != null ? order.getBank().getBankId() : null,
                order.getBank() != null ? order.getBank().getBankCode() : null,
                order.getProduct() != null ? order.getProduct().getProductId() : null,
                order.getProduct() != null ? order.getProduct().getProductCode() : null,
                order.getDispatcher() != null ? order.getDispatcher().getDispatcherId() : null,
                order.getDispatcher() != null ? order.getDispatcher().getName() : null,
                order.getServiceType(),
                order.getDestinationState(),
                order.getCustomerType(),
                order.getRecipientName(),
                order.getRecipientPhone(),
                order.getDeliveryAddress(),
                order.getPincode(),
                order.getStatus(),
                order.getTrackingId(),
                "/dispatch-order/" + order.getOrderId() + "/track",
                order.getFailureReason(),
                order.getRetryCount(),
                order.getCreatedAt(),
                order.getUpdatedAt(),
                order.getDispatchedAt(),
                order.getDeliveredOn());
    }
}
