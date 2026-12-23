package com.commerce.commerceapp.customer.internal.services;

import com.commerce.commerceapp.customer.internal.dto.AddressResponse;
import com.commerce.commerceapp.customer.internal.dto.CreateAddressRequest;
import com.commerce.commerceapp.customer.internal.dto.DeliveryAvailabilityResponse;
import com.commerce.commerceapp.customer.internal.models.CustomerAddress;
import com.commerce.commerceapp.customer.internal.repositories.CustomerAddressRepository;
import com.commerce.commerceapp.shared.exception.BadRequestException;
import com.commerce.commerceapp.shared.exception.ResourceNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Set;
import java.util.UUID;

@Service
public class AddressService {

    private static final Set<String> DELIVERABLE_COUNTRIES = Set.of(
            "US", "CA", "GB", "IN", "DE", "FR", "AU"
    );

    private final CustomerAddressRepository addressRepository;

    public AddressService(CustomerAddressRepository addressRepository) {
        this.addressRepository = addressRepository;
    }

    @Transactional(readOnly = true)
    public List<AddressResponse> listAddresses(UUID customerId) {
        return addressRepository.findByCustomerIdOrderByDefaultAddressDescCreatedAtDesc(customerId)
                .stream()
                .map(address -> {
                    DeliveryCheck check = checkDelivery(address.getCountryCode(), address.getPostalCode());
                    return AddressResponse.from(address, check.deliverable(), check.message());
                })
                .toList();
    }

    @Transactional
    public AddressResponse addAddress(UUID customerId, CreateAddressRequest request) {
        DeliveryCheck deliveryCheck = checkDelivery(request.countryCode(), request.postalCode());
        if (!deliveryCheck.deliverable()) {
            throw new BadRequestException("DELIVERY_UNAVAILABLE", deliveryCheck.message());
        }

        List<CustomerAddress> existing = addressRepository.findByCustomerIdOrderByDefaultAddressDescCreatedAtDesc(customerId);
        boolean shouldBeDefault = request.defaultAddress() || existing.isEmpty();

        if (shouldBeDefault) {
            for (CustomerAddress address : existing) {
                if (address.isDefaultAddress()) {
                    address.setDefaultAddress(false);
                    addressRepository.save(address);
                }
            }
        }

        CustomerAddress saved = addressRepository.save(new CustomerAddress(
                UUID.randomUUID(),
                customerId,
                request.fullName(),
                request.phoneNumber(),
                request.line1(),
                request.line2(),
                request.city(),
                request.state(),
                request.postalCode(),
                request.countryCode(),
                shouldBeDefault
        ));

        return AddressResponse.from(saved, deliveryCheck.deliverable(), deliveryCheck.message());
    }

    @Transactional(readOnly = true)
    public DeliveryAvailabilityResponse validateDelivery(UUID customerId, UUID addressId) {
        CustomerAddress address = addressRepository.findByIdAndCustomerId(addressId, customerId)
                .orElseThrow(() -> new ResourceNotFoundException("ADDRESS_NOT_FOUND", "Address not found"));
        DeliveryCheck check = checkDelivery(address.getCountryCode(), address.getPostalCode());
        return new DeliveryAvailabilityResponse(address.getId(), check.deliverable(), check.message());
    }

    @Transactional
    public void deleteAddress(UUID customerId, UUID addressId) {
        CustomerAddress address = addressRepository.findByIdAndCustomerId(addressId, customerId)
                .orElseThrow(() -> new ResourceNotFoundException("ADDRESS_NOT_FOUND", "Address not found"));
        addressRepository.delete(address);
    }

    @Transactional(readOnly = true)
    public CustomerAddress resolveAndValidateForCheckout(UUID customerId, UUID addressId) {
        CustomerAddress address;
        if (addressId != null) {
            address = addressRepository.findByIdAndCustomerId(addressId, customerId)
                    .orElseThrow(() -> new ResourceNotFoundException("ADDRESS_NOT_FOUND", "Selected shipping address not found"));
        } else {
            address = addressRepository.findByCustomerIdAndDefaultAddressTrue(customerId)
                    .orElseThrow(() -> new BadRequestException("ADDRESS_REQUIRED", "A shipping address is required for checkout"));
        }

        DeliveryCheck check = checkDelivery(address.getCountryCode(), address.getPostalCode());
        if (!check.deliverable()) {
            throw new BadRequestException("DELIVERY_UNAVAILABLE", check.message());
        }
        return address;
    }

    private DeliveryCheck checkDelivery(String countryCode, String postalCode) {
        if (countryCode == null || !DELIVERABLE_COUNTRIES.contains(countryCode)) {
            return new DeliveryCheck(false, "Delivery is not available in country '" + countryCode + "'");
        }
        if (postalCode == null || postalCode.isBlank() || postalCode.startsWith("000")) {
            return new DeliveryCheck(false, "Delivery is not available for postal code '" + postalCode + "'");
        }
        return new DeliveryCheck(true, "Delivery available");
    }

    private record DeliveryCheck(boolean deliverable, String message) {
    }
}
