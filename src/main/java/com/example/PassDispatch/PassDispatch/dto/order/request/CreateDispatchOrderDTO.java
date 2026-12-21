package com.example.PassDispatch.PassDispatch.dto.order.request;

import com.example.PassDispatch.PassDispatch.entity.CustomerType;
import com.example.PassDispatch.PassDispatch.entity.States;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class CreateDispatchOrderDTO {
    @NotBlank(message = "Bank order reference is required")
    @Size(max = 255, message = "Bank order reference must not exceed 255 characters")
    private String bankOrderRef;

    @NotNull(message = "Bank ID is required")
    @Positive(message = "Bank ID must be positive")
    private Long bankId;

    @NotNull(message = "Product ID is required")
    @Positive(message = "Product ID must be positive")
    private Long productId;

    @NotNull(message = "Customer type is required")
    private CustomerType customerType;

    @NotNull(message = "Destination state is required")
    private States destinationState;

    @NotBlank(message = "Recipient name is required")
    @Size(max = 255, message = "Recipient name must not exceed 255 characters")
    private String recipientName;

    @NotBlank(message = "Recipient phone is required")
    @Pattern(regexp = "^[0-9+\\-\\s]{7,20}$", message = "Recipient phone must be 7 to 20 digits")
    private String recipientPhone;

    @NotBlank(message = "Delivery address is required")
    @Size(max = 500, message = "Delivery address must not exceed 500 characters")
    private String deliveryAddress;

    @NotBlank(message = "Pincode is required")
    @Pattern(regexp = "^[0-9]{6}$", message = "Pincode must be exactly 6 digits")
    private String pincode;
}
