
package com.project.frauddetection.controller;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;

import com.project.frauddetection.model.User;
import com.project.frauddetection.repository.UserRepository;
import com.project.frauddetection.security.JwtUtil;

import jakarta.validation.Valid;
import io.jsonwebtoken.Claims;

@RestController
@RequestMapping("/auth")
public class AuthController {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtUtil jwtUtil;

    // Constructor injection
    public AuthController(
            UserRepository userRepository,
            PasswordEncoder passwordEncoder,
            JwtUtil jwtUtil) {

        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtUtil = jwtUtil;
    }

    // USER REGISTRATION
    @PostMapping("/register")
    public String register(@Valid @RequestBody User user) {

        // Check whether username already exists
        if (userRepository.findByUsername(user.getUsername()) != null) {
            return "Username already exists";
        }

        // Encrypt password using BCrypt
        user.setPassword(passwordEncoder.encode(user.getPassword()));

        // Assign default role
        user.setRole("CUSTOMER");

        // Save user
        userRepository.save(user);

        return "User registered successfully";
    }

    // USER LOGIN
    @PostMapping("/login")
    public String login(@RequestBody User user) {

        // Find user by username
        User existingUser =
                userRepository.findByUsername(user.getUsername());

        if (existingUser == null) {
            return "User not found";
        }

        // Verify password
        if (!passwordEncoder.matches(
                user.getPassword(),
                existingUser.getPassword())) {

            return "Invalid password";
        }

        // Generate JWT token
        String token = jwtUtil.generateToken(
                existingUser.getUsername(),
                existingUser.getRole()
        );

        return token;
    }

    // SECURE ENDPOINT
    @GetMapping("/secure")
    public String secureEndpoint(
            @RequestHeader("Authorization") String token) {

        // Check Bearer token
        if (token == null || !token.startsWith("Bearer ")) {
            throw new IllegalArgumentException(
                    "Bearer token is required");
        }

        // Extract JWT token
        token = token.substring(7);

        // Validate JWT token
        Claims claims = jwtUtil.validateToken(token);

        return "Hello " + claims.getSubject()
                + ", Role: " + claims.get("role");
    }
}
