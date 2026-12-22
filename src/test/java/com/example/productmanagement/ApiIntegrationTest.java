package com.example.productmanagement;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

/** Functional API test: real security, service and in-memory database. */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class ApiIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void productsRequireAuthentication() throws Exception {
        mockMvc.perform(get("/api/products"))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/products").header(HttpHeaders.AUTHORIZATION, "Bearer not-a-token"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void pagesAndAssetsArePublic() throws Exception {
        mockMvc.perform(get("/")).andExpect(redirectedUrl("/products"));
        mockMvc.perform(get("/login")).andExpect(status().isOk());
        mockMvc.perform(get("/products")).andExpect(status().isOk());
        mockMvc.perform(get("/js/common.js")).andExpect(status().isOk());
        mockMvc.perform(get("/webjars/bootstrap/5.3.3/css/bootstrap.min.css")).andExpect(status().isOk());
    }

    @Test
    void registerLoginAndManageProducts() throws Exception {
        String credentials = """
                {"username": "Tester", "password": "password123"}""";
        mockMvc.perform(json(post("/api/auth/register"), credentials))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.username").value("tester"));
        mockMvc.perform(json(post("/api/auth/register"), credentials))
                .andExpect(status().isConflict());
        mockMvc.perform(json(post("/api/auth/login"), """
                        {"username": "tester", "password": "wrong-password"}"""))
                .andExpect(status().isUnauthorized());

        String response = mockMvc.perform(json(post("/api/auth/login"), credentials))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        String bearer = "Bearer " + objectMapper.readTree(response).get("token").asText();

        String created = mockMvc.perform(json(post("/api/products"), """
                        {"name": "Gaming Laptop", "price": 2000.50}""")
                        .header(HttpHeaders.AUTHORIZATION, bearer))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.createdAt").isNotEmpty())
                .andReturn().getResponse().getContentAsString();
        int id = objectMapper.readTree(created).get("id").asInt();

        mockMvc.perform(get("/api/products/search?name=LAPTOP&minPrice=2000&maxPrice=2001")
                        .header(HttpHeaders.AUTHORIZATION, bearer))
                .andExpect(jsonPath("$.totalElements").value(1));
        mockMvc.perform(get("/api/products/search?maxPrice=100").header(HttpHeaders.AUTHORIZATION, bearer))
                .andExpect(jsonPath("$.totalElements").value(0));
        // "%" is searched literally, not as a wildcard.
        mockMvc.perform(get("/api/products/search").param("name", "%").header(HttpHeaders.AUTHORIZATION, bearer))
                .andExpect(jsonPath("$.totalElements").value(0));

        mockMvc.perform(json(put("/api/products/" + id), """
                        {"name": "Office Laptop", "price": 900}""")
                        .header(HttpHeaders.AUTHORIZATION, bearer))
                .andExpect(status().isOk());
        mockMvc.perform(get("/api/products/" + id).header(HttpHeaders.AUTHORIZATION, bearer))
                .andExpect(jsonPath("$.name").value("Office Laptop"));

        mockMvc.perform(delete("/api/products/" + id).header(HttpHeaders.AUTHORIZATION, bearer))
                .andExpect(status().isNoContent())
                .andExpect(content().string(""));
        mockMvc.perform(get("/api/products/" + id).header(HttpHeaders.AUTHORIZATION, bearer))
                .andExpect(status().isNotFound());
    }

    private MockHttpServletRequestBuilder json(MockHttpServletRequestBuilder request, String body) {
        return request.contentType(MediaType.APPLICATION_JSON).content(body);
    }
}
