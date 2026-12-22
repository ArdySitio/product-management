package com.example.productmanagement.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.math.BigDecimal;
import java.util.Date;
import java.util.List;

import com.example.productmanagement.dto.PageResponse;
import com.example.productmanagement.dto.ProductRequest;
import com.example.productmanagement.dto.ProductResponse;
import com.example.productmanagement.exception.ResourceNotFoundException;
import com.example.productmanagement.service.ProductService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

/** Controller only: the service is mocked and security is covered by the integration test. */
@WebMvcTest(ProductController.class)
@AutoConfigureMockMvc(addFilters = false)
class ProductControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private ProductService productService;

    private final ProductResponse laptop =
            new ProductResponse(1, "Laptop", "14 inch", new BigDecimal("1500.00"), new Date());

    private final PageResponse<ProductResponse> onePage = new PageResponse<>(List.of(laptop), 0, 10, 1, 1);

    @Test
    void listReturnsProducts() throws Exception {
        when(productService.search(null, null, null, 0, 10)).thenReturn(onePage);

        mockMvc.perform(get("/api/products"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].name").value("Laptop"))
                .andExpect(jsonPath("$.totalElements").value(1));
    }

    @Test
    void searchPassesFiltersToService() throws Exception {
        when(productService.search("lap", new BigDecimal("100"), new BigDecimal("2000"), 0, 10))
                .thenReturn(onePage);

        mockMvc.perform(get("/api/products/search?name=lap&minPrice=100&maxPrice=2000"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].id").value(1));
    }

    @Test
    void searchWithInvalidParameterReturns400() throws Exception {
        mockMvc.perform(get("/api/products/search?minPrice=abc"))
                .andExpect(status().isBadRequest());
        mockMvc.perform(get("/api/products?size=1000"))
                .andExpect(status().isBadRequest());
        verifyNoInteractions(productService);
    }

    @Test
    void findByIdReturnsProduct() throws Exception {
        when(productService.findById(1)).thenReturn(laptop);

        mockMvc.perform(get("/api/products/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Laptop"));
    }

    @Test
    void findByIdReturns404WhenMissing() throws Exception {
        when(productService.findById(99)).thenThrow(new ResourceNotFoundException("Product not found with id 99"));

        mockMvc.perform(get("/api/products/99"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.detail").value("Product not found with id 99"));
    }

    @Test
    void createReturns201WithLocation() throws Exception {
        when(productService.create(any(ProductRequest.class))).thenReturn(laptop);

        mockMvc.perform(post("/api/products")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name": "Laptop", "description": "14 inch", "price": 1500}"""))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", "/api/products/1"));
    }

    @Test
    void createWithInvalidInputReturns400WithFieldErrors() throws Exception {
        mockMvc.perform(post("/api/products")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name": " ", "price": -1}"""))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.name").value("Name is required"))
                .andExpect(jsonPath("$.errors.price").value("Price must be greater than 0"));
        verifyNoInteractions(productService);
    }

    @Test
    void createWithMalformedJsonReturns400() throws Exception {
        mockMvc.perform(post("/api/products").contentType(MediaType.APPLICATION_JSON).content("{"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void updateReturnsProduct() throws Exception {
        when(productService.update(eq(1), any(ProductRequest.class))).thenReturn(laptop);

        mockMvc.perform(put("/api/products/1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name": "Laptop", "price": 1500}"""))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Laptop"));
    }

    @Test
    void deleteReturns204() throws Exception {
        mockMvc.perform(delete("/api/products/1"))
                .andExpect(status().isNoContent());
        verify(productService).delete(1);
    }

    @Test
    void deleteReturns404WhenMissing() throws Exception {
        doThrow(new ResourceNotFoundException("Product not found with id 9")).when(productService).delete(9);

        mockMvc.perform(delete("/api/products/9"))
                .andExpect(status().isNotFound());
    }

    @Test
    void unexpectedErrorReturns500WithoutDetails() throws Exception {
        when(productService.findById(1)).thenThrow(new IllegalStateException("secret internals"));

        mockMvc.perform(get("/api/products/1"))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.detail").value("An unexpected error occurred"));
    }
}
