package com.commerce.commerceapp.identity.internal.repository;

import com.commerce.commerceapp.identity.RoleName;
import com.commerce.commerceapp.identity.internal.domain.Role;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

public interface RoleRepository extends JpaRepository<Role, UUID> {

    Optional<Role> findByName(RoleName name);

    Set<Role> findByNameIn(Collection<RoleName> names);
}
