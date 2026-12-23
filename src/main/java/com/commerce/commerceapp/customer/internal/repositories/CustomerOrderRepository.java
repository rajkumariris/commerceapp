package com.commerce.commerceapp.customer.internal.repositories;

import com.commerce.commerceapp.customer.internal.models.CustomerOrder;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface CustomerOrderRepository extends JpaRepository<CustomerOrder, UUID> {
}
