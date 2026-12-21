package com.example.PassDispatch.PassDispatch.service;

import com.example.PassDispatch.PassDispatch.dto.ResponseListDTO;
import com.example.PassDispatch.PassDispatch.dto.product.request.CreateProductDTO;
import com.example.PassDispatch.PassDispatch.dto.product.request.UpdateStockDTO;
import com.example.PassDispatch.PassDispatch.dto.product.response.GetProductDTO;

public interface ProductService {
    ResponseListDTO getAllProducts(int pageNo, int pageSize);

    GetProductDTO getProduct(Long id);

    GetProductDTO createProduct(CreateProductDTO createProductDTO);

    GetProductDTO updateStock(Long id, UpdateStockDTO updateStockDTO);

    boolean deleteProduct(Long id);
}
