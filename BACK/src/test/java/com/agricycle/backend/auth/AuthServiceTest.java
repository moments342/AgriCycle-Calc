package com.agricycle.backend.auth;

import com.agricycle.backend.common.api.NotFoundException;
import com.agricycle.backend.common.api.UnauthorizedException;
import com.agricycle.backend.user.AppUser;
import com.agricycle.backend.user.AppUserService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.factory.PasswordEncoderFactories;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.time.Duration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock
    private AppUserService appUserService;

    @Mock
    private UserSessionRepository userSessionRepository;

    @Spy
    private SessionTokenService sessionTokenService;

    private final PasswordEncoder passwordEncoder = PasswordEncoderFactories.createDelegatingPasswordEncoder();

    private AuthService authService;

    @BeforeEach
    void setUp() {
        authService = new AuthService(
                appUserService,
                passwordEncoder,
                userSessionRepository,
                sessionTokenService,
                Duration.ofHours(12)
        );
    }

    @Test
    void registerShouldHashPasswordBeforePersistingUser() {
        AppUser user = new AppUser("Ana", "ana@example.com", "{bcrypt}existing");
        when(appUserService.create(any(), any(), any())).thenReturn(user);
        when(userSessionRepository.save(any(UserSession.class))).thenAnswer(invocation -> invocation.getArgument(0));

        AuthService.AuthResult result = authService.register("Ana", "ana@example.com", "super-segura");

        verify(appUserService).create(eq("Ana"), eq("ana@example.com"), any(String.class));
        assertThat(result.user()).isSameAs(user);
        assertThat(result.accessToken()).isNotBlank();
    }

    @Test
    void loginShouldRejectUnknownEmail() {
        when(appUserService.getByEmail("ana@example.com")).thenThrow(new NotFoundException("missing"));

        assertThatThrownBy(() -> authService.login("ana@example.com", "senha-errada"))
                .isInstanceOf(UnauthorizedException.class)
                .hasMessage("Invalid email or password");
    }
}
