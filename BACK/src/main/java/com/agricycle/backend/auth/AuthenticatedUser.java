package com.agricycle.backend.auth;

import java.util.UUID;

public record AuthenticatedUser(
        UUID id,
        String email
) {
}
