package com.example.productmanagement.service;

import java.util.Locale;

import com.example.productmanagement.dto.AuthResponse;
import com.example.productmanagement.dto.LoginRequest;
import com.example.productmanagement.dto.RegisterRequest;
import com.example.productmanagement.exception.DuplicateResourceException;
import com.example.productmanagement.model.User;
import com.example.productmanagement.repository.UserRepository;
import com.example.productmanagement.security.JwtService;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

@Service
public class AuthServiceImpl implements AuthService {

    private static final Logger log = LogManager.getLogger(AuthServiceImpl.class);

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;

    public AuthServiceImpl(UserRepository userRepository, PasswordEncoder passwordEncoder, JwtService jwtService) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
    }

    @Override
    public AuthResponse register(RegisterRequest request) {
        String username = normalize(request.username());
        if (userRepository.existsByUsername(username)) {
            throw new DuplicateResourceException("Username is already taken");
        }
        userRepository.save(new User(username, passwordEncoder.encode(request.password())));
        log.info("User registered: {}", username);
        return new AuthResponse(jwtService.generateToken(username), username);
    }

    @Override
    public AuthResponse login(LoginRequest request) {
        User user = userRepository.findByUsername(normalize(request.username()))
                .filter(found -> passwordEncoder.matches(request.password(), found.getPassword()))
                .orElseThrow(() -> {
                    log.warn("Failed login attempt");
                    return new BadCredentialsException("Invalid username or password");
                });
        log.info("User logged in: {}", user.getUsername());
        return new AuthResponse(jwtService.generateToken(user.getUsername()), user.getUsername());
    }

    /** Usernames are case-insensitive. */
    private String normalize(String username) {
        return username.trim().toLowerCase(Locale.ROOT);
    }
}
