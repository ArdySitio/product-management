package com.example.productmanagement.service;

import java.math.BigDecimal;

import com.example.productmanagement.dto.PageResponse;
import com.example.productmanagement.dto.ProductRequest;
import com.example.productmanagement.dto.ProductResponse;
import com.example.productmanagement.exception.BadRequestException;
import com.example.productmanagement.exception.ResourceNotFoundException;
import com.example.productmanagement.model.Product;
import com.example.productmanagement.repository.ProductRepository;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class ProductServiceImpl implements ProductService {

    private static final Logger log = LogManager.getLogger(ProductServiceImpl.class);

    /** Largest value the price column can hold. */
    private static final BigDecimal MAX_PRICE = new BigDecimal("9999999999999.99");

    private final ProductRepository productRepository;

    public ProductServiceImpl(ProductRepository productRepository) {
        this.productRepository = productRepository;
    }

    @Override
    public PageResponse<ProductResponse> search(String name, BigDecimal minPrice, BigDecimal maxPrice,
                                                int page, int size) {
        String keyword = name == null ? "" : name.trim();
        BigDecimal min = minPrice == null ? BigDecimal.ZERO : minPrice;
        BigDecimal max = maxPrice == null ? MAX_PRICE : maxPrice;
        if (min.compareTo(max) > 0) {
            throw new BadRequestException("minPrice must not be greater than maxPrice");
        }
        PageRequest pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt", "id"));
        return PageResponse.from(productRepository
                .findByNameContainingIgnoreCaseAndPriceBetween(keyword, min, max, pageable)
                .map(ProductResponse::from));
    }

    @Override
    public ProductResponse findById(int id) {
        return ProductResponse.from(getProduct(id));
    }

    @Override
    @Transactional
    public ProductResponse create(ProductRequest request) {
        Product product = new Product();
        apply(request, product);
        Product saved = productRepository.save(product);
        log.info("Product created: id={}", saved.getId());
        return ProductResponse.from(saved);
    }

    @Override
    @Transactional
    public ProductResponse update(int id, ProductRequest request) {
        Product product = getProduct(id);
        apply(request, product);
        log.info("Product updated: id={}", id);
        return ProductResponse.from(product);
    }

    @Override
    @Transactional
    public void delete(int id) {
        productRepository.delete(getProduct(id));
        log.info("Product deleted: id={}", id);
    }

    private Product getProduct(int id) {
        return productRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Product not found with id " + id));
    }

    private void apply(ProductRequest request, Product product) {
        product.setName(request.name().trim());
        product.setDescription(request.description());
        product.setPrice(request.price());
    }
}
