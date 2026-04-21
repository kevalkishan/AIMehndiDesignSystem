package com.example.MehdiDemoApplication.controller;

import com.example.MehdiDemoApplication.Utility.StringUtil;
import com.example.MehdiDemoApplication.dto.AuthRequest;
import com.example.MehdiDemoApplication.dto.AuthResponse;
import com.example.MehdiDemoApplication.dto.GuestSessionResponse;
import com.example.MehdiDemoApplication.security.JwtUtil;
import com.example.MehdiDemoApplication.service.AuthService;
import io.jsonwebtoken.Jwt;
import jakarta.validation.Valid;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private static final Logger log = LoggerFactory.getLogger(AuthController.class);

    private final AuthService authService;
    private final JwtUtil jwtUtil;
    public AuthController(AuthService authService, JwtUtil jwtUtil) {
        this.authService = authService;
        this.jwtUtil=jwtUtil;
    }

    @PostMapping("/register")
    public AuthResponse register(@Valid @RequestBody AuthRequest request) {
        log.info("Register endpoint called for email={}", request.email());
        return authService.register(request);
    }

    @PostMapping("/login")
    public AuthResponse login(@Valid @RequestBody AuthRequest request) {
        log.info("Login endpoint called for email={}", request.email());
        return authService.loginViaJWTAuthMechanism(request);
    }

    @PostMapping("/guest/session")
    public GuestSessionResponse guestSession(){
        log.info("Creating stable GuestId");
        return authService.createGuestToken();
    }
}
