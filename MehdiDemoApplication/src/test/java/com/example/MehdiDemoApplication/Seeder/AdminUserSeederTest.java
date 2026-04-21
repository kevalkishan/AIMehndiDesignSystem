package com.example.MehdiDemoApplication.Seeder;

import com.example.MehdiDemoApplication.model.AppUser;
import com.example.MehdiDemoApplication.model.Role;
import com.example.MehdiDemoApplication.repository.AppUserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AdminUserSeederTest {

    @Mock
    private AppUserRepository appUserRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    private AdminUserSeeder adminUserSeeder;

    @BeforeEach
    void setUp() {
        adminUserSeeder = new AdminUserSeeder(appUserRepository, passwordEncoder);
    }

    @Test
    void seed_shouldCreateAdmin_whenMissing() {
        when(appUserRepository.findByEmailIgnoreCase("admin@mehdi.ai")).thenReturn(java.util.Optional.empty());
        when(passwordEncoder.encode("admin123")).thenReturn("hashed-admin-password");

        adminUserSeeder.seed();

        ArgumentCaptor<AppUser> adminCaptor = ArgumentCaptor.forClass(AppUser.class);
        verify(appUserRepository).save(adminCaptor.capture());
        AppUser admin = adminCaptor.getValue();
        assertEquals("admin@mehdi.ai", admin.getEmail());
        assertEquals("hashed-admin-password", admin.getPasswordHash());
        assertEquals(Role.ADMIN, admin.getRole());
        assertEquals(0, admin.getCredits());
    }

    @Test
    void seed_shouldBeIdempotent_whenAdminAlreadyExists() {
        when(appUserRepository.findByEmailIgnoreCase("admin@mehdi.ai")).thenReturn(java.util.Optional.of(new AppUser()));

        adminUserSeeder.seed();

        verify(appUserRepository, never()).save(any(AppUser.class));
        verify(passwordEncoder, never()).encode(anyString());
    }
}
