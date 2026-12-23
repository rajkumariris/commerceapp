package com.commerce.commerceapp.customer.internal.dto;

import com.commerce.commerceapp.customer.internal.models.CustomerAddress;

import java.time.Instant;
import java.util.UUID;

public record AddressResponse(
        UUID id,
        String fullName,
        String phoneNumber,
        String line1,
        String line2,
        String city,
        String state,
        String postalCode,
        String countryCode,
        boolean defaultAddress,
        boolean deliverable,
        String deliveryMessage,
        Instant createdAt
) {
    public static AddressResponse from(CustomerAddress address, boolean deliverable, String deliveryMessage) {
        return new AddressResponse(
                address.getId(),
                address.getFullName(),
                address.getPhoneNumber(),
                address.getLine1(),
                address.getLine2(),
                address.getCity(),
                address.getState(),
                address.getPostalCode(),
                address.getCountryCode(),
                address.isDefaultAddress(),
                deliverable,
                deliveryMessage,
                address.getCreatedAt()
        );
    }
}
