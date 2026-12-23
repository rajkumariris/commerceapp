package com.commerce.commerceapp.customer.internal.controllers;

import com.commerce.commerceapp.customer.internal.dto.CheckoutRequest;
import com.commerce.commerceapp.customer.internal.dto.CheckoutResponse;
import com.commerce.commerceapp.customer.internal.services.CheckoutService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping("/api/checkout")
public class CheckoutController {

    private final CheckoutService checkoutService;

    public CheckoutController(CheckoutService checkoutService) {
        this.checkoutService = checkoutService;
    }

    @PostMapping
    public ResponseEntity<CheckoutResponse> checkout(
            @RequestBody(required = false) CheckoutRequest request,
            @AuthenticationPrincipal Jwt jwt
    ) {
        UUID customerId = UUID.fromString(jwt.getSubject());
        UUID addressId = request == null ? null : request.addressId();
        CheckoutResponse response = checkoutService.checkout(customerId, addressId);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }
}
