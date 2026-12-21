package com.example.PassDispatch.PassDispatch.controller;

import com.example.PassDispatch.PassDispatch.dto.ResourceUpdateDTO;
import com.example.PassDispatch.PassDispatch.dto.product.request.CreateProductDTO;
import com.example.PassDispatch.PassDispatch.dto.product.request.UpdateStockDTO;
import com.example.PassDispatch.PassDispatch.dto.product.response.GetProductDTO;
import com.example.PassDispatch.PassDispatch.service.ProductService;
import jakarta.validation.Valid;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/product")
@Slf4j
public class ProductController {

    private final ProductService productService;

    public ProductController(ProductService productService) {
        this.productService = productService;
    }

    @GetMapping
    public ResponseEntity<?> getAllProducts(
            @RequestParam(defaultValue = "0") int pageNo,
            @RequestParam(defaultValue = "5") int pageSize
    ) {
        log.atInfo().setMessage("Request received at getAllProducts").log();
        return ResponseEntity.status(HttpStatus.OK).body(productService.getAllProducts(pageNo, pageSize));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ResourceUpdateDTO> getProduct(@PathVariable Long id) {
        log.atInfo().setMessage("Request received to get Product with ID {}").addArgument(id).log();
        GetProductDTO product = productService.getProduct(id);
        return ResponseEntity.status(HttpStatus.OK)
                .body(new ResourceUpdateDTO(HttpStatus.OK.value(), "Product Found", product));
    }

    @PostMapping
    public ResponseEntity<ResourceUpdateDTO> createProduct(@Valid @RequestBody CreateProductDTO createProductDTO) {
        log.atInfo().setMessage("Request received at createProduct").log();
        GetProductDTO created = productService.createProduct(createProductDTO);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(new ResourceUpdateDTO(HttpStatus.CREATED.value(), "New Product Created", created));
    }

    @PatchMapping("/{id}/stock")
    public ResponseEntity<ResourceUpdateDTO> updateStock(
            @PathVariable Long id,
            @Valid @RequestBody UpdateStockDTO updateStockDTO
    ) {
        log.atInfo().setMessage("Request received to update stock for Product ID {}").addArgument(id).log();
        GetProductDTO updated = productService.updateStock(id, updateStockDTO);
        return ResponseEntity.status(HttpStatus.OK)
                .body(new ResourceUpdateDTO(HttpStatus.OK.value(), "Product Stock Updated", updated));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<ResourceUpdateDTO> deleteProduct(@PathVariable Long id) {
        productService.deleteProduct(id);
        log.atInfo().setMessage("Request received at deleteProduct {}").addArgument(id).log();
        return ResponseEntity.status(HttpStatus.GONE)
                .body(new ResourceUpdateDTO(HttpStatus.GONE.value(), "Product Deleted.", new Object()));
    }
}
