package com.agricycle.backend.auth;

import com.agricycle.backend.common.api.NotFoundException;
import com.agricycle.backend.common.api.UnauthorizedException;
import com.agricycle.backend.user.AppUser;
import com.agricycle.backend.user.AppUserService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.OffsetDateTime;
import java.util.UUID;

@Service
public class AuthService {

    private final AppUserService appUserService;
    private final PasswordEncoder passwordEncoder;
    private final UserSessionRepository userSessionRepository;
    private final SessionTokenService sessionTokenService;
    private final Duration tokenTtl;

    public AuthService(
            AppUserService appUserService,
            PasswordEncoder passwordEncoder,
            UserSessionRepository userSessionRepository,
            SessionTokenService sessionTokenService,
            @Value("${app.security.token-ttl}") Duration tokenTtl
    ) {
        this.appUserService = appUserService;
        this.passwordEncoder = passwordEncoder;
        this.userSessionRepository = userSessionRepository;
        this.sessionTokenService = sessionTokenService;
        this.tokenTtl = tokenTtl;
    }

    @Transactional
    public AuthResult register(String fullName, String email, String password) {
        AppUser user = appUserService.create(fullName, email, passwordEncoder.encode(password));
        return createSessionFor(user);
    }

    @Transactional
    public AuthResult login(String email, String password) {
        AppUser user;
        try {
            user = appUserService.getByEmail(email);
        } catch (NotFoundException exception) {
            throw new UnauthorizedException("Invalid email or password");
        }
        if (!passwordEncoder.matches(password, user.getPasswordHash())) {
            throw new UnauthorizedException("Invalid email or password");
        }
        return createSessionFor(user);
    }

    @Transactional(readOnly = true)
    public UserSession authenticate(String token) {
        UserSession session = userSessionRepository.findByTokenHashAndRevokedAtIsNull(sessionTokenService.hash(token))
                .orElseThrow(() -> new UnauthorizedException("Invalid or expired token"));
        if (!session.isActiveAt(OffsetDateTime.now())) {
            throw new UnauthorizedException("Invalid or expired token");
        }
        return session;
    }

    @Transactional
    public void markSessionUsed(UUID sessionId) {
        userSessionRepository.findById(sessionId).ifPresent(session -> session.markUsed(OffsetDateTime.now()));
    }

    @Transactional
    public void logout(String token) {
        userSessionRepository.findByTokenHashAndRevokedAtIsNull(sessionTokenService.hash(token))
                .ifPresent(session -> session.revoke(OffsetDateTime.now()));
    }

    private AuthResult createSessionFor(AppUser user) {
        String rawToken = sessionTokenService.generateToken();
        OffsetDateTime now = OffsetDateTime.now();
        UserSession session = userSessionRepository.save(new UserSession(
                user,
                sessionTokenService.hash(rawToken),
                now.plus(tokenTtl),
                now
        ));
        return new AuthResult(rawToken, session.getExpiresAt(), user);
    }

    public record AuthResult(
            String accessToken,
            OffsetDateTime expiresAt,
            AppUser user
    ) {
    }
}
