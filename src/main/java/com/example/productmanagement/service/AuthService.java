package com.example.productmanagement.service;

import com.example.productmanagement.dto.AuthResponse;
import com.example.productmanagement.dto.LoginRequest;
import com.example.productmanagement.dto.RegisterRequest;

public interface AuthService {

    AuthResponse register(RegisterRequest request);

    AuthResponse login(LoginRequest request);
}
