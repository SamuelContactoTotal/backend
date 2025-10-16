package com.callcenter.controller;

import com.callcenter.dto.LoginRequest;
import com.callcenter.dto.LoginResponse;
import com.callcenter.model.User;
import com.callcenter.service.AuthService;
import jakarta.validation.Valid;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private static final Logger logger = LoggerFactory.getLogger(AuthController.class);

    @Autowired
    private AuthService authService;

    @Autowired
    private org.springframework.security.crypto.password.PasswordEncoder passwordEncoder;

    @PostMapping("/login")
    public ResponseEntity<?> login(@Valid @RequestBody LoginRequest loginRequest) {
        try {
            logger.info("Login request for user: {}", loginRequest.getUsername());
            logger.debug("Request body - username: {}, password length: {}",
                loginRequest.getUsername(),
                loginRequest.getPassword() != null ? loginRequest.getPassword().length() : 0);

            LoginResponse response = authService.login(loginRequest);
            logger.info("Login successful for user: {}", loginRequest.getUsername());
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            logger.error("Login failed for user: {} - Error: {}", loginRequest.getUsername(), e.getMessage(), e);
            return ResponseEntity.badRequest().body("Invalid username or password: " + e.getMessage());
        }
    }

    @PostMapping("/register")
    public ResponseEntity<?> register(@Valid @RequestBody User user) {
        try {
            logger.info("Registration request for user: {}", user.getUsername());
            User registeredUser = authService.registerUser(user);
            return ResponseEntity.ok(registeredUser);
        } catch (Exception e) {
            logger.error("Registration failed for user: {}", user.getUsername(), e);
            return ResponseEntity.badRequest().body(e.getMessage());
        }
    }

    @GetMapping("/me")
    public ResponseEntity<?> getCurrentUser() {
        try {
            User user = authService.getCurrentUser();
            return ResponseEntity.ok(user);
        } catch (Exception e) {
            logger.error("Error getting current user", e);
            return ResponseEntity.badRequest().body(e.getMessage());
        }
    }

    // Temporary debug endpoint - remove in production
    @GetMapping("/debug/hash/{password}")
    public ResponseEntity<?> generateHash(@PathVariable String password) {
        String hash = passwordEncoder.encode(password);
        logger.info("Generated hash for password: {}", hash);
        return ResponseEntity.ok("Hash: " + hash);
    }
}
