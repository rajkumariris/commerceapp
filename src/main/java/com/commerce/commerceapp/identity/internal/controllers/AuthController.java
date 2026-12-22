package com.commerce.commerceapp.identity.internal.controllers;

import com.commerce.commerceapp.identity.internal.services.AuthService;
import com.commerce.commerceapp.identity.internal.dto.AuthResponse;
import com.commerce.commerceapp.identity.internal.dto.LoginRequest;
import com.commerce.commerceapp.identity.internal.dto.LogoutRequest;
import com.commerce.commerceapp.identity.internal.dto.RefreshTokenRequest;
import com.commerce.commerceapp.identity.internal.dto.RegisterRequest;
import com.commerce.commerceapp.identity.internal.dto.UserResponse;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/auth")
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/register")
    public ResponseEntity<AuthResponse> register(@Valid @RequestBody RegisterRequest request) {
        AuthService.AuthResult result = authService.register(
                request.email(),
                request.password(),
                request.fullName()
        );
        return ResponseEntity.status(HttpStatus.CREATED).body(AuthResponse.from(result));
    }

    @PostMapping("/login")
    public ResponseEntity<AuthResponse> login(@Valid @RequestBody LoginRequest request) {
        AuthService.AuthResult result = authService.login(request.email(), request.password());
        return ResponseEntity.ok(AuthResponse.from(result));
    }

    @PostMapping("/refresh")
    public ResponseEntity<AuthResponse> refresh(@Valid @RequestBody RefreshTokenRequest request) {
        AuthService.AuthResult result = authService.refresh(request.refreshToken());
        return ResponseEntity.ok(AuthResponse.from(result));
    }

    @PostMapping("/logout")
    public ResponseEntity<Void> logout(@RequestBody(required = false) LogoutRequest request) {
        if (request != null) {
            authService.logout(request.refreshToken());
        }
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/me")
    public ResponseEntity<UserResponse> me(@AuthenticationPrincipal Jwt jwt) {
        UUID userId = UUID.fromString(jwt.getSubject());
        return ResponseEntity.ok(UserResponse.from(authService.getCurrentUser(userId)));
    }

    @PostMapping("/register-seller")
    public ResponseEntity<AuthResponse> registerSeller(@AuthenticationPrincipal Jwt jwt) {
        UUID userId = UUID.fromString(jwt.getSubject());
        AuthService.AuthResult result = authService.registerAsSeller(userId);
        return ResponseEntity.ok(AuthResponse.from(result));
    }
}
