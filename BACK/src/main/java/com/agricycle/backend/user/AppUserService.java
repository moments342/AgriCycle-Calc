package com.agricycle.backend.user;

import com.agricycle.backend.common.api.BadRequestException;
import com.agricycle.backend.common.api.NotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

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
        return appUserRepository.findByEmailIgnoreCase(email)
                .orElseThrow(() -> new NotFoundException("User not found for email: " + email));
    }

    @Transactional(readOnly = true)
    public boolean emailExists(String email) {
        return appUserRepository.existsByEmailIgnoreCase(email);
    }

    @Transactional
    public AppUser create(String fullName, String email, String passwordHash) {
        if (emailExists(email)) {
            throw new BadRequestException("Email already registered: " + email);
        }
        return appUserRepository.save(new AppUser(fullName, email, passwordHash));
    }
}
