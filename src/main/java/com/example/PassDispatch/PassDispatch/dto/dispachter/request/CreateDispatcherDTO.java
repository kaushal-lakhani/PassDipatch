package com.example.PassDispatch.PassDispatch.dto.dispachter.request;

import com.example.PassDispatch.PassDispatch.entity.DispatcherServices;
import com.example.PassDispatch.PassDispatch.entity.States;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.util.Set;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class CreateDispatcherDTO {
    @NotBlank(message = "Dispatcher name is required")
    @Size(max = 255, message = "Dispatcher name must not exceed 255 characters")
    private String name;

    @NotBlank(message = "Email is required")
    @Email(message = "Email must be valid")
    @Size(max = 255, message = "Email must not exceed 255 characters")
    private String email;

    @Size(max = 500, message = "API base URL must not exceed 500 characters")
    private String apiBaseURL;

    private String apiKey;

    @NotEmpty(message = "At least one service must be offered")
    private Set<DispatcherServices> servicesOffered;

    @NotEmpty(message = "At least one serviceable state must be selected")
    private Set<States> serviceableStates;

    @DecimalMin(value = "0.00", message = "Average order cost cannot be negative")
    private BigDecimal avgOrderCost;
}
