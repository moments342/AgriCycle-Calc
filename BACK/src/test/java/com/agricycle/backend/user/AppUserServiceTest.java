package com.agricycle.backend.user;

import com.agricycle.backend.common.api.BadRequestException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AppUserServiceTest {

    @Mock
    private AppUserRepository appUserRepository;

    @InjectMocks
    private AppUserService appUserService;

    @Test
    void createShouldNormalizeEmailBeforeSaving() {
        when(appUserRepository.existsByEmailIgnoreCase("ana@example.com")).thenReturn(false);
        when(appUserRepository.save(org.mockito.ArgumentMatchers.any(AppUser.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        AppUser created = appUserService.create("Ana", " Ana@Example.com ", "{bcrypt}hash");

        ArgumentCaptor<AppUser> captor = ArgumentCaptor.forClass(AppUser.class);
        verify(appUserRepository).save(captor.capture());
        assertThat(captor.getValue().getEmail()).isEqualTo("ana@example.com");
        assertThat(created.getEmail()).isEqualTo("ana@example.com");
    }

    @Test
    void createShouldTranslateUniqueConstraintViolationIntoBadRequest() {
        when(appUserRepository.existsByEmailIgnoreCase("ana@example.com")).thenReturn(false);
        when(appUserRepository.save(org.mockito.ArgumentMatchers.any(AppUser.class)))
                .thenThrow(new DataIntegrityViolationException("duplicate key"));

        assertThatThrownBy(() -> appUserService.create("Ana", "Ana@Example.com", "{bcrypt}hash"))
                .isInstanceOf(BadRequestException.class)
                .hasMessage("Email already registered: ana@example.com");
    }

    @Test
    void getByEmailShouldNormalizeInput() {
        AppUser user = new AppUser("Ana", "ana@example.com", "{bcrypt}hash");
        when(appUserRepository.findByEmailIgnoreCase("ana@example.com")).thenReturn(Optional.of(user));

        AppUser found = appUserService.getByEmail(" Ana@Example.com ");

        assertThat(found).isSameAs(user);
        verify(appUserRepository).findByEmailIgnoreCase("ana@example.com");
    }
}
