package com.agricycle.backend.farm;

import com.agricycle.backend.common.api.BadRequestException;
import com.agricycle.backend.common.api.NotFoundException;
import com.agricycle.backend.user.AppUser;
import com.agricycle.backend.user.AppUserService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

@Service
public class FarmService {

    private final FarmRepository farmRepository;
    private final AppUserService appUserService;

    public FarmService(FarmRepository farmRepository, AppUserService appUserService) {
        this.farmRepository = farmRepository;
        this.appUserService = appUserService;
    }

    @Transactional(readOnly = true)
    public List<Farm> findAll(UUID ownerId) {
        return farmRepository.findByOwnerId(ownerId);
    }

    @Transactional(readOnly = true)
    public Farm getByIdOwnedBy(UUID ownerId, UUID id) {
        return farmRepository.findByIdAndOwnerId(id, ownerId)
                .orElseThrow(() -> new NotFoundException("Farm not found: " + id));
    }

    @Transactional
    public Farm getByIdOwnedByForUpdate(UUID ownerId, UUID id) {
        return farmRepository.lockByIdAndOwnerId(id, ownerId)
                .orElseThrow(() -> new NotFoundException("Farm not found: " + id));
    }

    @Transactional
    public Farm create(UUID ownerId, String name, String location, BigDecimal totalAreaHectares, BigDecimal productiveAreaHectares) {
        if (productiveAreaHectares.compareTo(totalAreaHectares) > 0) {
            throw new BadRequestException("Productive area cannot be greater than total area");
        }
        AppUser owner = appUserService.getById(ownerId);
        Farm farm = new Farm(owner, name, location, totalAreaHectares, productiveAreaHectares);
        return farmRepository.save(farm);
    }

    @Transactional
    public Farm update(UUID ownerId, UUID id, String name, String location, BigDecimal totalAreaHectares, BigDecimal productiveAreaHectares) {
        if (productiveAreaHectares.compareTo(totalAreaHectares) > 0) {
            throw new BadRequestException("Productive area cannot be greater than total area");
        }
        Farm farm = getByIdOwnedByForUpdate(ownerId, id);
        farm.update(name, location, totalAreaHectares, productiveAreaHectares);
        return farm;
    }
}
