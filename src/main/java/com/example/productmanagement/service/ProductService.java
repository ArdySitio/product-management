package com.example.productmanagement.service;

import java.math.BigDecimal;

import com.example.productmanagement.dto.PageResponse;
import com.example.productmanagement.dto.ProductRequest;
import com.example.productmanagement.dto.ProductResponse;

public interface ProductService {

    /** Every filter is optional; passing null for all of them lists all products. */
    PageResponse<ProductResponse> search(String name, BigDecimal minPrice, BigDecimal maxPrice, int page, int size);

    ProductResponse findById(int id);

    ProductResponse create(ProductRequest request);

    ProductResponse update(int id, ProductRequest request);

    void delete(int id);
}
