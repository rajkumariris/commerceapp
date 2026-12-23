package com.commerce.commerceapp.customer.internal.services;

import com.commerce.commerceapp.customer.internal.dto.CartItemResponse;
import com.commerce.commerceapp.customer.internal.dto.CartResponse;
import com.commerce.commerceapp.customer.internal.models.Cart;
import com.commerce.commerceapp.customer.internal.models.CartItem;
import com.commerce.commerceapp.customer.internal.repositories.CartRepository;
import com.commerce.commerceapp.seller.ProductQueryApi;
import com.commerce.commerceapp.seller.ProductSummary;
import com.commerce.commerceapp.shared.exception.ConflictException;
import com.commerce.commerceapp.shared.exception.ResourceNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Service
public class CartService {

    private final CartRepository cartRepository;
    private final ProductQueryApi productQueryApi;

    public CartService(CartRepository cartRepository, ProductQueryApi productQueryApi) {
        this.cartRepository = cartRepository;
        this.productQueryApi = productQueryApi;
    }

    @Transactional(readOnly = true)
    public CartResponse getCart(UUID customerId) {
        Cart cart = cartRepository.findByCustomerId(customerId).orElse(null);
        if (cart == null) {
            return new CartResponse(null, customerId, List.of(), 0, BigDecimal.ZERO, "USD");
        }
        return toCartResponse(cart);
    }

    @Transactional
    public CartResponse addItem(UUID customerId, UUID productId, int quantity) {
        ProductSummary product = findActiveProductOrThrow(productId);

        Cart cart = cartRepository.findByCustomerId(customerId)
                .orElseGet(() -> new Cart(UUID.randomUUID(), customerId));

        int existingQty = cart.findItemByProductId(productId).map(CartItem::getQuantity).orElse(0);
        int requestedTotal = existingQty + quantity;
        if (product.stockQuantity() < requestedTotal) {
            throw new ConflictException(
                    "INSUFFICIENT_STOCK",
                    "Insufficient stock for product '" + product.name() + "' (available: " + product.stockQuantity() + ")"
            );
        }

        cart.addOrIncrementItem(productId, quantity);
        Cart saved = cartRepository.save(cart);
        return toCartResponse(saved);
    }

    @Transactional
    public CartResponse updateItemQuantity(UUID customerId, UUID productId, int quantity) {
        Cart cart = cartRepository.findByCustomerId(customerId)
                .orElseThrow(() -> new ResourceNotFoundException("CART_NOT_FOUND", "Cart not found"));

        CartItem item = cart.findItemByProductId(productId)
                .orElseThrow(() -> new ResourceNotFoundException("CART_ITEM_NOT_FOUND", "Product not found in cart"));

        ProductSummary product = findActiveProductOrThrow(productId);
        if (product.stockQuantity() < quantity) {
            throw new ConflictException(
                    "INSUFFICIENT_STOCK",
                    "Insufficient stock for product '" + product.name() + "' (available: " + product.stockQuantity() + ")"
            );
        }

        item.setQuantity(quantity);
        Cart saved = cartRepository.save(cart);
        return toCartResponse(saved);
    }

    @Transactional
    public void removeItem(UUID customerId, UUID productId) {
        Cart cart = cartRepository.findByCustomerId(customerId)
                .orElseThrow(() -> new ResourceNotFoundException("CART_NOT_FOUND", "Cart not found"));

        if (!cart.removeItem(productId)) {
            throw new ResourceNotFoundException("CART_ITEM_NOT_FOUND", "Product not found in cart");
        }
        cartRepository.save(cart);
    }

    @Transactional
    public void clearCart(UUID customerId) {
        cartRepository.findByCustomerId(customerId).ifPresent(cart -> {
            cart.clearItems();
            cartRepository.save(cart);
        });
    }

    private ProductSummary findActiveProductOrThrow(UUID productId) {
        return productQueryApi.findActiveById(productId)
                .orElseThrow(() -> new ResourceNotFoundException("PRODUCT_NOT_FOUND", "Product not found or unavailable"));
    }

    private CartResponse toCartResponse(Cart cart) {
        List<CartItemResponse> itemResponses = new ArrayList<>();
        BigDecimal totalAmount = BigDecimal.ZERO;
        int totalItems = 0;
        String currency = "USD";

        for (CartItem item : cart.getItems()) {
            Optional<ProductSummary> productOpt = productQueryApi.findActiveById(item.getProductId());
            if (productOpt.isPresent()) {
                ProductSummary product = productOpt.get();
                BigDecimal lineTotal = product.price().multiply(BigDecimal.valueOf(item.getQuantity()));
                boolean available = product.stockQuantity() >= item.getQuantity();
                currency = product.currency();
                totalAmount = totalAmount.add(lineTotal);
                totalItems += item.getQuantity();
                itemResponses.add(new CartItemResponse(
                        product.id(),
                        product.sku(),
                        product.name(),
                        product.price(),
                        product.currency(),
                        item.getQuantity(),
                        lineTotal,
                        product.stockQuantity(),
                        available,
                        product.imageUrl()
                ));
            } else {
                totalItems += item.getQuantity();
                itemResponses.add(new CartItemResponse(
                        item.getProductId(),
                        null,
                        "Unavailable product",
                        BigDecimal.ZERO,
                        currency,
                        item.getQuantity(),
                        BigDecimal.ZERO,
                        0,
                        false,
                        null
                ));
            }
        }

        return new CartResponse(
                cart.getId(),
                cart.getCustomerId(),
                itemResponses,
                totalItems,
                totalAmount,
                currency
        );
    }
}
