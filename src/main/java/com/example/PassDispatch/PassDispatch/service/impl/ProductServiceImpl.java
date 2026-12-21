package com.example.PassDispatch.PassDispatch.service.impl;

import com.example.PassDispatch.PassDispatch.dto.ResponseListDTO;
import com.example.PassDispatch.PassDispatch.dto.product.request.CreateProductDTO;
import com.example.PassDispatch.PassDispatch.dto.product.request.UpdateStockDTO;
import com.example.PassDispatch.PassDispatch.dto.product.response.GetProductDTO;
import com.example.PassDispatch.PassDispatch.entity.Product;
import com.example.PassDispatch.PassDispatch.exception.BaseException;
import com.example.PassDispatch.PassDispatch.exception.IdNotFoundException;
import com.example.PassDispatch.PassDispatch.repository.ProductRepository;
import com.example.PassDispatch.PassDispatch.service.ProductService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;

@Service
@Slf4j
public class ProductServiceImpl implements ProductService {

    private final ProductRepository productRepository;

    public ProductServiceImpl(ProductRepository productRepository) {
        this.productRepository = productRepository;
    }

    @Override
    public ResponseListDTO getAllProducts(int pageNo, int pageSize) {
        Page<GetProductDTO> page = productRepository
                .findAll(PageRequest.of(pageNo, pageSize))
                .map(this::toDTO);
        log.atInfo().setMessage("Got product page {} with size {}").addArgument(pageNo).addArgument(pageSize).log();
        return new ResponseListDTO(page);
    }

    @Override
    public GetProductDTO getProduct(Long id) {
        Product product = findProductOrThrow(id);
        return toDTO(product);
    }

    @Override
    public GetProductDTO createProduct(CreateProductDTO dto) {
        if (dto.getProductCode() == null || dto.getProductCode().isBlank()
                || dto.getName() == null || dto.getName().isBlank()
                || dto.getProductType() == null) {
            throw new BaseException(
                    HttpStatus.BAD_REQUEST,
                    "Product code, name, and product type are required",
                    "Missing required fields in CreateProductDTO"
            );
        }

        if (productRepository.existsByProductCode(dto.getProductCode())) {
            throw new BaseException(
                    HttpStatus.CONFLICT,
                    "Product with code " + dto.getProductCode() + " already exists",
                    "Duplicate productCode: " + dto.getProductCode()
            );
        }

        int initialStock = dto.getStockQuantity() != null ? dto.getStockQuantity() : 0;
        if (initialStock < 0) {
            throw new BaseException(
                    HttpStatus.BAD_REQUEST,
                    "Stock quantity cannot be negative",
                    "Invalid initial stockQuantity: " + initialStock
            );
        }

        Product product = new Product();
        product.setProductCode(dto.getProductCode().trim());
        product.setName(dto.getName().trim());
        product.setProductType(dto.getProductType());
        product.setStockQuantity(initialStock);

        productRepository.save(product);
        log.atInfo().setMessage("New product created with id {}").addArgument(product.getProductId()).log();
        return toDTO(product);
    }

    @Override
    public GetProductDTO updateStock(Long id, UpdateStockDTO dto) {
        if (dto.getStockQuantity() == null || dto.getStockQuantity() < 0) {
            throw new BaseException(
                    HttpStatus.BAD_REQUEST,
                    "Stock quantity must be 0 or greater",
                    "Invalid stockQuantity: " + dto.getStockQuantity()
            );
        }

        Product product = findProductOrThrow(id);
        product.setStockQuantity(dto.getStockQuantity());
        product.setUpdatedAt(LocalDateTime.now());
        productRepository.save(product);

        log.atInfo().setMessage("Updated stock for product id {} to {}")
                .addArgument(id).addArgument(dto.getStockQuantity()).log();
        return toDTO(product);
    }

    @Override
    public boolean deleteProduct(Long id) {
        Product product = findProductOrThrow(id);
        productRepository.delete(product);
        log.atInfo().setMessage("Deleted product with id {}").addArgument(id).log();
        return true;
    }

    private Product findProductOrThrow(Long id) {
        return productRepository.findById(id)
                .orElseThrow(() -> new IdNotFoundException(
                        HttpStatus.NOT_FOUND,
                        "Product with given ID not found",
                        "Product with ID " + id + " not found"
                ));
    }

    private GetProductDTO toDTO(Product product) {
        return new GetProductDTO(
                product.getProductId(),
                product.getProductCode(),
                product.getName(),
                product.getProductType(),
                product.getStockQuantity(),
                product.isActive(),
                product.getCreatedAt(),
                product.getUpdatedAt()
        );
    }
}
