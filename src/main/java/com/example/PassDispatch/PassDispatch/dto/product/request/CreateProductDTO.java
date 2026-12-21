package com.example.PassDispatch.PassDispatch.dto.product.request;

import com.example.PassDispatch.PassDispatch.entity.ProductType;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class CreateProductDTO {
    private String productCode;
    private String name;
    private ProductType productType;
    private Integer stockQuantity;
}
