package com.commerce.commerceapp.customer.internal.controllers;

import com.commerce.commerceapp.customer.internal.dto.AddToCartRequest;
import com.commerce.commerceapp.customer.internal.dto.CartResponse;
import com.commerce.commerceapp.customer.internal.dto.UpdateCartItemRequest;
import com.commerce.commerceapp.customer.internal.services.CartService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping("/api/cart")
public class CartController {

    private final CartService cartService;

    public CartController(CartService cartService) {
        this.cartService = cartService;
    }

    @GetMapping
    public ResponseEntity<CartResponse> getCart(@AuthenticationPrincipal Jwt jwt) {
        return ResponseEntity.ok(cartService.getCart(extractCustomerId(jwt)));
    }

    @PostMapping("/items")
    public ResponseEntity<CartResponse> addItem(
            @Valid @RequestBody AddToCartRequest request,
            @AuthenticationPrincipal Jwt jwt
    ) {
        return ResponseEntity.ok(cartService.addItem(
                extractCustomerId(jwt),
                request.productId(),
                request.quantity()
        ));
    }

    @PutMapping("/items/{productId}")
    public ResponseEntity<CartResponse> updateItemQuantity(
            @PathVariable UUID productId,
            @Valid @RequestBody UpdateCartItemRequest request,
            @AuthenticationPrincipal Jwt jwt
    ) {
        return ResponseEntity.ok(cartService.updateItemQuantity(
                extractCustomerId(jwt),
                productId,
                request.quantity()
        ));
    }

    @DeleteMapping("/items/{productId}")
    public ResponseEntity<Void> removeItem(
            @PathVariable UUID productId,
            @AuthenticationPrincipal Jwt jwt
    ) {
        cartService.removeItem(extractCustomerId(jwt), productId);
        return ResponseEntity.noContent().build();
    }

    @DeleteMapping
    public ResponseEntity<Void> clearCart(@AuthenticationPrincipal Jwt jwt) {
        cartService.clearCart(extractCustomerId(jwt));
        return ResponseEntity.noContent().build();
    }

    private static UUID extractCustomerId(Jwt jwt) {
        return UUID.fromString(jwt.getSubject());
    }
}
