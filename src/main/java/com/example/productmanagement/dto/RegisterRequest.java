package com.example.productmanagement.dto;

import java.nio.charset.StandardCharsets;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record RegisterRequest(
        @NotBlank(message = "Username is required")
        @Pattern(regexp = "[A-Za-z0-9._-]{3,50}",
                message = "Username must be 3-50 characters: letters, digits, dot, underscore or dash")
        String username,

        @NotBlank(message = "Password is required")
        @Size(min = 8, message = "Password must be at least 8 characters")
        String password) {

    /** BCrypt only accepts up to 72 bytes. */
    @JsonIgnore
    @AssertTrue(message = "Password is too long (maximum 72 bytes)")
    public boolean isPasswordWithinLimit() {
        return password == null || password.getBytes(StandardCharsets.UTF_8).length <= 72;
    }
}
