package com.example.productmanagement.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import com.example.productmanagement.dto.ProductRequest;
import com.example.productmanagement.exception.BadRequestException;
import com.example.productmanagement.exception.ResourceNotFoundException;
import com.example.productmanagement.model.Product;
import com.example.productmanagement.repository.ProductRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;

@ExtendWith(MockitoExtension.class)
class ProductServiceImplTest {

    @Mock
    private ProductRepository productRepository;

    @InjectMocks
    private ProductServiceImpl productService;

    @Test
    void searchWithoutFiltersUsesDefaults() {
        when(productRepository.findByNameContainingIgnoreCaseAndPriceBetween(
                eq(""), eq(BigDecimal.ZERO), eq(new BigDecimal("9999999999999.99")), any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(product("Laptop"))));

        var result = productService.search(null, null, null, 0, 10);

        assertThat(result.content()).extracting("name").containsExactly("Laptop");
    }

    @Test
    void searchRejectsInvertedPriceRange() {
        assertThatThrownBy(() -> productService.search(null, BigDecimal.TEN, BigDecimal.ONE, 0, 10))
                .isInstanceOf(BadRequestException.class);
    }

    @Test
    void createTrimsNameAndSaves() {
        when(productRepository.save(any(Product.class))).thenAnswer(call -> call.getArgument(0));

        var result = productService.create(new ProductRequest("  Mouse  ", "Wireless", BigDecimal.TEN));

        assertThat(result.name()).isEqualTo("Mouse");
        assertThat(result.price()).isEqualByComparingTo("10");
    }

    @Test
    void updateChangesExistingProduct() {
        Product existing = product("Old");
        when(productRepository.findById(1)).thenReturn(Optional.of(existing));

        productService.update(1, new ProductRequest("New", null, BigDecimal.ONE));

        assertThat(existing.getName()).isEqualTo("New");
        assertThat(existing.getPrice()).isEqualByComparingTo("1");
    }

    @Test
    void deleteRemovesExistingProduct() {
        Product existing = product("Laptop");
        when(productRepository.findById(1)).thenReturn(Optional.of(existing));

        productService.delete(1);

        verify(productRepository).delete(existing);
    }

    @Test
    void findByIdFailsWhenMissing() {
        when(productRepository.findById(5)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> productService.findById(5))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    private Product product(String name) {
        Product product = new Product();
        product.setName(name);
        product.setPrice(BigDecimal.TEN);
        return product;
    }
}
