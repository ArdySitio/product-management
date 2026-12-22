package com.example.productmanagement.dto;

import java.math.BigDecimal;
import java.util.Date;

import com.example.productmanagement.model.Product;

public record ProductResponse(int id, String name, String description, BigDecimal price, Date createdAt) {

    public static ProductResponse from(Product product) {
        return new ProductResponse(product.getId(), product.getName(), product.getDescription(),
                product.getPrice(), product.getCreatedAt());
    }
}
