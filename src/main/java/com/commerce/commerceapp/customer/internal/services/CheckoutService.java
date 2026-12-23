package com.commerce.commerceapp.customer.internal.services;

import com.commerce.commerceapp.customer.internal.dto.CheckoutResponse;
import com.commerce.commerceapp.customer.internal.models.Cart;
import com.commerce.commerceapp.customer.internal.models.CartItem;
import com.commerce.commerceapp.customer.internal.models.CustomerAddress;
import com.commerce.commerceapp.customer.internal.models.CustomerOrder;
import com.commerce.commerceapp.customer.internal.models.OrderItem;
import com.commerce.commerceapp.customer.internal.repositories.CartRepository;
import com.commerce.commerceapp.customer.internal.repositories.CustomerOrderRepository;
import com.commerce.commerceapp.seller.ProductQueryApi;
import com.commerce.commerceapp.seller.ProductSummary;
import com.commerce.commerceapp.shared.exception.BadRequestException;
import com.commerce.commerceapp.shared.exception.ConflictException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.UUID;

@Service
public class CheckoutService {

    private final CartRepository cartRepository;
    private final CustomerOrderRepository orderRepository;
    private final AddressService addressService;
    private final ProductQueryApi productQueryApi;

    public CheckoutService(
            CartRepository cartRepository,
            CustomerOrderRepository orderRepository,
            AddressService addressService,
            ProductQueryApi productQueryApi
    ) {
        this.cartRepository = cartRepository;
        this.orderRepository = orderRepository;
        this.addressService = addressService;
        this.productQueryApi = productQueryApi;
    }

    @Transactional
    public CheckoutResponse checkout(UUID customerId, UUID addressId) {
        Cart cart = cartRepository.findByCustomerId(customerId).orElse(null);
        if (cart == null || cart.getItems().isEmpty()) {
            throw new BadRequestException("EMPTY_CART", "Cannot checkout with an empty cart");
        }

        CustomerAddress shippingAddress = addressService.resolveAndValidateForCheckout(customerId, addressId);

        BigDecimal totalAmount = BigDecimal.ZERO;
        String currency = null;

        CustomerOrder order = new CustomerOrder(
                UUID.randomUUID(),
                customerId,
                shippingAddress.getId(),
                "CONFIRMED",
                BigDecimal.ZERO,
                "USD",
                shippingAddress
        );

        for (CartItem cartItem : cart.getItems()) {
            ProductSummary product = productQueryApi.findActiveById(cartItem.getProductId())
                    .orElseThrow(() -> new BadRequestException(
                            "PRODUCT_UNAVAILABLE",
                            "Product is no longer available: " + cartItem.getProductId()
                    ));

            if (product.stockQuantity() < cartItem.getQuantity()) {
                throw new ConflictException(
                        "INSUFFICIENT_STOCK",
                        "Insufficient stock for product '" + product.name() + "' (available: " + product.stockQuantity() + ")"
                );
            }

            if (currency == null) {
                currency = product.currency();
            }

            BigDecimal lineTotal = product.price().multiply(BigDecimal.valueOf(cartItem.getQuantity()));
            totalAmount = totalAmount.add(lineTotal);

            order.addItem(new OrderItem(
                    UUID.randomUUID(),
                    order,
                    product.id(),
                    product.sku(),
                    product.name(),
                    product.price(),
                    product.currency(),
                    cartItem.getQuantity(),
                    lineTotal
            ));
        }

        CustomerOrder finalOrder = new CustomerOrder(
                order.getId(),
                customerId,
                shippingAddress.getId(),
                "CONFIRMED",
                totalAmount,
                currency == null ? "USD" : currency,
                shippingAddress
        );
        for (OrderItem item : order.getItems()) {
            finalOrder.addItem(new OrderItem(
                    item.getId(),
                    finalOrder,
                    item.getProductId(),
                    item.getSku(),
                    item.getProductName(),
                    item.getUnitPrice(),
                    item.getCurrency(),
                    item.getQuantity(),
                    item.getLineTotal()
            ));
        }

        CustomerOrder savedOrder = orderRepository.save(finalOrder);

        cart.clearItems();
        cartRepository.save(cart);

        return CheckoutResponse.from(savedOrder);
    }
}
