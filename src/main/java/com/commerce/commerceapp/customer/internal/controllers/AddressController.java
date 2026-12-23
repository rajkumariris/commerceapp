package com.commerce.commerceapp.customer.internal.controllers;

import com.commerce.commerceapp.customer.internal.dto.AddressResponse;
import com.commerce.commerceapp.customer.internal.dto.CreateAddressRequest;
import com.commerce.commerceapp.customer.internal.dto.DeliveryAvailabilityResponse;
import com.commerce.commerceapp.customer.internal.services.AddressService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/addresses")
public class AddressController {

    private final AddressService addressService;

    public AddressController(AddressService addressService) {
        this.addressService = addressService;
    }

    @GetMapping
    public ResponseEntity<List<AddressResponse>> listAddresses(@AuthenticationPrincipal Jwt jwt) {
        return ResponseEntity.ok(addressService.listAddresses(extractCustomerId(jwt)));
    }

    @PostMapping
    public ResponseEntity<AddressResponse> addAddress(
            @Valid @RequestBody CreateAddressRequest request,
            @AuthenticationPrincipal Jwt jwt
    ) {
        AddressResponse created = addressService.addAddress(extractCustomerId(jwt), request);
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    @GetMapping("/{id}/delivery-availability")
    public ResponseEntity<DeliveryAvailabilityResponse> validateDelivery(
            @PathVariable UUID id,
            @AuthenticationPrincipal Jwt jwt
    ) {
        return ResponseEntity.ok(addressService.validateDelivery(extractCustomerId(jwt), id));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteAddress(
            @PathVariable UUID id,
            @AuthenticationPrincipal Jwt jwt
    ) {
        addressService.deleteAddress(extractCustomerId(jwt), id);
        return ResponseEntity.noContent().build();
    }

    private static UUID extractCustomerId(Jwt jwt) {
        return UUID.fromString(jwt.getSubject());
    }
}
