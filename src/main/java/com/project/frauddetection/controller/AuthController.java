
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

    // Constructor injection
    public AuthController(
            UserRepository userRepository,
            PasswordEncoder passwordEncoder) {

        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    // USER REGISTRATION
    @PostMapping("/register")
    public String register(@Valid @RequestBody User user) {

        if (userRepository.findByUsername(user.getUsername()) != null) {
            return "Username already exists";
        }

        // Encrypt password
        user.setPassword(passwordEncoder.encode(user.getPassword()));

        // Assign default role to prevent privilege escalation
        user.setRole("CUSTOMER");

        userRepository.save(user);

        return "User registered successfully";
    }

    // USER LOGIN
    @PostMapping("/login")
    public String login(@RequestBody User user) {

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
        String token = JwtUtil.generateToken(
                existingUser.getUsername(),
                existingUser.getRole()
        );

        return token;
    }

    // SECURE ENDPOINT
    @GetMapping("/secure")
    public String secureEndpoint(
            @RequestHeader("Authorization") String token) {

        token = token.replace("Bearer ", "");

        Claims claims = JwtUtil.validateToken(token);

        return "Hello " + claims.getSubject()
                + ", Role: " + claims.get("role");
    }
}
