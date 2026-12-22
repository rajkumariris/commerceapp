package com.commerce.commerceapp.identity.internal.repository;

import com.commerce.commerceapp.identity.RoleName;
import com.commerce.commerceapp.identity.internal.domain.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;
import java.util.UUID;

public interface UserRepository extends JpaRepository<User, UUID> {

    Optional<User> findByEmail(String email);

    boolean existsByEmail(String email);

    @Query("SELECT COUNT(DISTINCT u) FROM User u JOIN u.roles r WHERE r.name = :roleName AND u.enabled = true")
    long countEnabledUsersWithRole(@Param("roleName") RoleName roleName);
}
