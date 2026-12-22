package com.commerce.commerceapp.identity.internal.services;

import com.commerce.commerceapp.identity.RoleName;
import com.commerce.commerceapp.identity.UserRegisteredEvent;
import com.commerce.commerceapp.identity.UserRolesUpdatedEvent;
import com.commerce.commerceapp.identity.UserSummary;
import com.commerce.commerceapp.identity.internal.models.Role;
import com.commerce.commerceapp.identity.internal.models.User;
import com.commerce.commerceapp.identity.internal.repositories.RoleRepository;
import com.commerce.commerceapp.identity.internal.repositories.UserRepository;
import com.commerce.commerceapp.shared.exception.ConflictException;
import com.commerce.commerceapp.shared.exception.ForbiddenException;
import com.commerce.commerceapp.shared.exception.ResourceNotFoundException;
import com.commerce.commerceapp.shared.exception.UnauthorizedException;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Set;
import java.util.UUID;

@Service
public class AuthService {

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtTokenService jwtTokenService;
    private final RefreshTokenService refreshTokenService;
    private final ApplicationEventPublisher eventPublisher;

    public AuthService(
            UserRepository userRepository,
            RoleRepository roleRepository,
            PasswordEncoder passwordEncoder,
            JwtTokenService jwtTokenService,
            RefreshTokenService refreshTokenService,
            ApplicationEventPublisher eventPublisher
    ) {
        this.userRepository = userRepository;
        this.roleRepository = roleRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtTokenService = jwtTokenService;
        this.refreshTokenService = refreshTokenService;
        this.eventPublisher = eventPublisher;
    }

    @Transactional
    public AuthResult register(String email, String password, String fullName) {
        String normalizedEmail = User.normalizeEmail(email);
        if (userRepository.existsByEmail(normalizedEmail)) {
            throw new ConflictException("EMAIL_ALREADY_EXISTS", "An account with this email already exists");
        }

        Role customerRole = roleRepository.findByName(RoleName.CUSTOMER)
                .orElseThrow(() -> new IllegalStateException("Default CUSTOMER role is missing from database"));

        User user = new User(
                UUID.randomUUID(),
                normalizedEmail,
                passwordEncoder.encode(password),
                fullName,
                true,
                Set.of(customerRole)
        );
        User saved = userRepository.save(user);

        eventPublisher.publishEvent(new UserRegisteredEvent(
                saved.getId(),
                saved.getEmail(),
                saved.getFullName(),
                saved.getRoleNames(),
                Instant.now()
        ));

        return issueTokens(saved);
    }

    @Transactional
    public AuthResult login(String email, String password) {
        String normalizedEmail = User.normalizeEmail(email);
        User user = userRepository.findByEmail(normalizedEmail)
                .orElseThrow(() -> new UnauthorizedException("INVALID_CREDENTIALS", "Invalid email or password"));

        if (!passwordEncoder.matches(password, user.getPasswordHash())) {
            throw new UnauthorizedException("INVALID_CREDENTIALS", "Invalid email or password");
        }

        if (!user.isEnabled()) {
            throw new UnauthorizedException("ACCOUNT_DISABLED", "User account is disabled");
        }

        return issueTokens(user);
    }

    @Transactional(noRollbackFor = UnauthorizedException.class)
    public AuthResult refresh(String refreshToken) {
        RefreshTokenService.RotatedRefreshToken rotated = refreshTokenService.rotate(refreshToken);
        JwtTokenService.IssuedAccessToken accessToken = jwtTokenService.issueAccessToken(rotated.user());
        return new AuthResult(
                accessToken.token(),
                accessToken.expiresInSeconds(),
                rotated.newRawToken(),
                toSummary(rotated.user())
        );
    }

    @Transactional
    public void logout(String refreshToken) {
        refreshTokenService.revoke(refreshToken);
    }

    @Transactional(readOnly = true)
    public UserSummary getCurrentUser(UUID userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("USER_NOT_FOUND", "User not found"));
        return toSummary(user);
    }

    @Transactional
    public AuthResult registerAsSeller(UUID userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("USER_NOT_FOUND", "User not found"));

        if (!user.isEnabled()) {
            throw new ForbiddenException("ACCOUNT_DISABLED", "User account is disabled");
        }
        if (user.hasRole(RoleName.SELLER)) {
            throw new ConflictException("ALREADY_A_SELLER", "User is already registered as a seller");
        }

        Role sellerRole = roleRepository.findByName(RoleName.SELLER)
                .orElseThrow(() -> new IllegalStateException("SELLER role is missing from database"));

        user.addRole(sellerRole);
        User saved = userRepository.save(user);
        refreshTokenService.revokeAllForUser(saved.getId());

        eventPublisher.publishEvent(new UserRolesUpdatedEvent(
                saved.getId(),
                saved.getRoleNames(),
                Instant.now()
        ));

        return issueTokens(saved);
    }

    private AuthResult issueTokens(User user) {
        JwtTokenService.IssuedAccessToken accessToken = jwtTokenService.issueAccessToken(user);
        RefreshTokenService.IssuedRefreshToken refreshToken = refreshTokenService.issue(user);
        return new AuthResult(
                accessToken.token(),
                accessToken.expiresInSeconds(),
                refreshToken.rawToken(),
                toSummary(user)
        );
    }

    static UserSummary toSummary(User user) {
        return new UserSummary(
                user.getId(),
                user.getEmail(),
                user.getFullName(),
                user.isEnabled(),
                user.getRoleNames(),
                user.getCreatedAt()
        );
    }

    public record AuthResult(
            String accessToken,
            long expiresInSeconds,
            String refreshToken,
            UserSummary user
    ) {
    }
}
