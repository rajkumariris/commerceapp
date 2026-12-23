package com.commerce.commerceapp.customer.internal.repositories;

import com.commerce.commerceapp.customer.internal.models.CustomerAddress;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface CustomerAddressRepository extends JpaRepository<CustomerAddress, UUID> {

    List<CustomerAddress> findByCustomerIdOrderByDefaultAddressDescCreatedAtDesc(UUID customerId);

    Optional<CustomerAddress> findByIdAndCustomerId(UUID id, UUID customerId);

    Optional<CustomerAddress> findByCustomerIdAndDefaultAddressTrue(UUID customerId);
}
