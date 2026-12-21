package com.example.PassDispatch.PassDispatch.dto.product.response;

import com.example.PassDispatch.PassDispatch.entity.ProductType;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class GetProductDTO {
    private Long productId;
    private String productCode;
    private String name;
    private ProductType productType;
    private int stockQuantity;
    private boolean active;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
