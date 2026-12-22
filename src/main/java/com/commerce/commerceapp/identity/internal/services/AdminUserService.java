package com.commerce.commerceapp.identity.internal.services;

import com.commerce.commerceapp.identity.RoleName;
import com.commerce.commerceapp.identity.UserRolesUpdatedEvent;
import com.commerce.commerceapp.identity.UserSummary;
import com.commerce.commerceapp.identity.internal.models.Role;
import com.commerce.commerceapp.identity.internal.models.User;
import com.commerce.commerceapp.identity.internal.repositories.RoleRepository;
import com.commerce.commerceapp.identity.internal.repositories.UserRepository;
import com.commerce.commerceapp.shared.exception.BadRequestException;
import com.commerce.commerceapp.shared.exception.ResourceNotFoundException;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Set;
import java.util.UUID;

@Service
public class AdminUserService {

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final RefreshTokenService refreshTokenService;
    private final ApplicationEventPublisher eventPublisher;

    public AdminUserService(
            UserRepository userRepository,
            RoleRepository roleRepository,
            RefreshTokenService refreshTokenService,
            ApplicationEventPublisher eventPublisher
    ) {
        this.userRepository = userRepository;
        this.roleRepository = roleRepository;
        this.refreshTokenService = refreshTokenService;
        this.eventPublisher = eventPublisher;
    }

    @Transactional(readOnly = true)
    public Page<UserSummary> listUsers(Pageable pageable) {
        return userRepository.findAll(pageable).map(AuthService::toSummary);
    }

    @Transactional(readOnly = true)
    public UserSummary getUser(UUID userId) {
        return AuthService.toSummary(findUserOrThrow(userId));
    }

    @Transactional
    public UserSummary updateRoles(UUID targetUserId, Set<RoleName> roleNames) {
        if (roleNames == null || roleNames.isEmpty()) {
            throw new BadRequestException("EMPTY_ROLES", "A user must have at least one role");
        }

        User user = findUserOrThrow(targetUserId);
        boolean removingAdmin = user.hasRole(RoleName.ADMIN) && !roleNames.contains(RoleName.ADMIN);
        if (removingAdmin && user.isEnabled() && userRepository.countEnabledUsersWithRole(RoleName.ADMIN) <= 1) {
            throw new BadRequestException("LAST_ADMIN", "Cannot remove ADMIN role from the last enabled administrator");
        }

        Set<Role> resolvedRoles = roleRepository.findByNameIn(roleNames);
        if (resolvedRoles.size() != roleNames.size()) {
            throw new BadRequestException("UNKNOWN_ROLE", "One or more requested roles do not exist");
        }

        user.replaceRoles(resolvedRoles);
        User saved = userRepository.save(user);
        refreshTokenService.revokeAllForUser(saved.getId());

        eventPublisher.publishEvent(new UserRolesUpdatedEvent(
                saved.getId(),
                saved.getRoleNames(),
                Instant.now()
        ));

        return AuthService.toSummary(saved);
    }

    @Transactional
    public UserSummary updateStatus(UUID actorUserId, UUID targetUserId, boolean enabled) {
        if (!enabled && actorUserId.equals(targetUserId)) {
            throw new BadRequestException("CANNOT_DISABLE_SELF", "Administrators cannot disable their own account");
        }

        User user = findUserOrThrow(targetUserId);
        if (!enabled && user.isEnabled() && user.hasRole(RoleName.ADMIN)
                && userRepository.countEnabledUsersWithRole(RoleName.ADMIN) <= 1) {
            throw new BadRequestException("LAST_ADMIN", "Cannot disable the last enabled administrator");
        }

        user.setEnabled(enabled);
        User saved = userRepository.save(user);

        if (!enabled) {
            refreshTokenService.revokeAllForUser(saved.getId());
        }

        return AuthService.toSummary(saved);
    }

    private User findUserOrThrow(UUID userId) {
        return userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("USER_NOT_FOUND", "User not found"));
    }
}
