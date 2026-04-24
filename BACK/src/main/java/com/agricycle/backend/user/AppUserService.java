package com.agricycle.backend.user;

import com.agricycle.backend.common.api.BadRequestException;
import com.agricycle.backend.common.api.NotFoundException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Locale;
import java.util.Optional;
import java.util.UUID;

@Service
public class AppUserService {

    private final AppUserRepository appUserRepository;

    public AppUserService(AppUserRepository appUserRepository) {
        this.appUserRepository = appUserRepository;
    }

    @Transactional(readOnly = true)
    public AppUser getById(UUID id) {
        return appUserRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("User not found: " + id));
    }

    @Transactional(readOnly = true)
    public AppUser getByEmail(String email) {
        return appUserRepository.findByEmailIgnoreCase(normalizeEmail(email))
                .orElseThrow(() -> new NotFoundException("User not found for email: " + email));
    }

    @Transactional(readOnly = true)
    public Optional<AppUser> findByEmail(String email) {
        return appUserRepository.findByEmailIgnoreCase(normalizeEmail(email));
    }

    @Transactional(readOnly = true)
    public boolean emailExists(String email) {
        return appUserRepository.existsByEmailIgnoreCase(normalizeEmail(email));
    }

    @Transactional
    public AppUser create(String fullName, String email, String passwordHash) {
        String normalizedEmail = normalizeEmail(email);
        if (emailExists(normalizedEmail)) {
            throw new BadRequestException("Email already registered: " + normalizedEmail);
        }
        try {
            return appUserRepository.save(new AppUser(fullName, normalizedEmail, passwordHash));
        } catch (DataIntegrityViolationException exception) {
            throw new BadRequestException("Email already registered: " + normalizedEmail);
        }
    }

    @Transactional
    public AppUser updatePassword(UUID userId, String passwordHash) {
        AppUser user = getById(userId);
        user.updatePasswordHash(passwordHash);
        return user;
    }

    private String normalizeEmail(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }
}
